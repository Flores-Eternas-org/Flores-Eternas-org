# Plan de corrección de stock — Flores Eternas LP

> Documento interno y autocontenido para implementar el control de inventario sin sobreventa.
> Fecha: 2026-12-28. Base analizada: `origin/testing` (último cambio funcional `f2e0b09`). Este documento no modifica código; es el plano para ejecutarlo. No hacer `git commit` ni `git push` sin orden expresa.

## 1. Resumen ejecutivo

Hoy la tienda **no descuenta stock en el flujo real de pagos con Wompi** y tampoco impide comprar un ramo sin unidades o marcado como no disponible. El único descuento existente está en un endpoint legado, no es atómico y marca pedidos como pagados sin verificar el pago. Además, el webhook de Wompi no es idempotente y puede sumar el mismo pago varias veces.

**Riesgo principal:** vender ramos que no existen (sobreventa), mostrar productos agotados como disponibles y tomar pagos que después no se pueden cumplir.

**Solución propuesta:** control de stock por **reservas transaccionales** con vencimiento, descuento definitivo solo al confirmar el pago, webhook idempotente y validación de disponibilidad en catálogo, carrito y checkout. La Fase 1 cubre solo `Ramo` (ramos predefinidos del catálogo). Adiciones (`Inventario`) y flores (`TipoFlor`) quedan como Fase 2.

## 2. Diagnóstico del estado actual

### 2.1 Modelo de datos existente

- **`Ramo`** (`model/Ramo.java`): tiene `disponible` (boolean) y `stock` (`Integer`, nullable). `stock == null` significa ilimitado; un entero representa unidades. También tiene `fotoRamo` como `@Lob` (base64 en base de datos; no es parte de esta corrección, pero conviene migrarlo después).
- **`Pedido`** (`model/Pedido.java`): maneja estados como `EN_PROCESO`, `EN_PREPARACION`, `PENDIENTE_DE_ENTREGA`, `ENTREGADO`, `CANCELADO`; campos de pago como `montoPagado`, `montoPendiente`, `estadoTransaccion`.
- **`Inventario`** (`model/Inventario.java`): stock para adiciones. No se valida ni se descuenta en los flujos de pedido.
- **`TipoFlor`** (`model/TipoFlor.java`): no tiene campo de stock. Los ramos personalizados usan flores y adiciones, no ramos predefinidos.

### 2.2 Flujos actuales y fallas

| Flujo | Punto de entrada | ¿Valida disponibilidad/stock? | ¿Descuenta stock? | Problema |
|---|---|---|---|---|
| Carrito del catálogo → Wompi | `POST /api/pagos/wompi/iniciar-rapido` → `PedidoService.crearPedidoPendiente` | No | No | Se puede pagar un ramo con `stock = 0`, con `disponible = false` o sin stock; nunca se reserva ni descuenta. |
| Ramo personalizado → Wompi | `PedidoService.crearPedidoPersonalizadoPendiente` y flujo de pago por token | No aplica a stock de ramos | No | No controla stock de flores ni de adiciones; hoy no existe stock de flores. |
| Pedido directo legado | `POST /api/pedidos` → `PedidoService.crearPedido(PedidoRequestDTO)` | No antes de crear | Sí, **después** de guardar | No valida `disponible` ni cantidad suficiente; usa `Math.max(0, stock - cantidad)`, puede tapar la sobreventa; marca `montoPagado = total` y `EN_PREPARACION` sin pago real. No lo usa el frontend actual. |
| Webhook Wompi | `WompiService.procesarWebhook` | No | No | No es idempotente: un `APPROVED` repetido vuelve a sumar `montoPagado`; no valida monto, moneda ni estado de la transacción. |
| Descuento de stock existente | `RamoService.descontarStock` | Parcial | No se invoca | Método sin uso, no atómico y sin bloqueo; no sirve como base para concurrencia. |

### 2.3 Otros problemas detectados

1. **Catálogo:** filtra principalmente por `disponible = true`; un ramo con `disponible = true` y `stock = 0` aparece como comprable.
2. **Detalle de producto:** desactiva compra solo cuando `!disponible`; no considera `stock = 0`.
3. **Carrito y pestañas abiertas:** el stock/estado puede quedar obsoleto; no hay revalidación al abrir el carrito ni antes de pagar.
4. **Pago aprobado sin stock:** si el webhook llega cuando ya no hay unidades, no existe una decisión definida (¿se reembolsa, se fabrica, se marca revisión?).
5. **Reserva inexistente:** entre iniciar el pago y recibir el webhook, el inventario no queda comprometido; dos clientes pueden pagar la última unidad.
6. **Cancelaciones:** no hay liberación de inventario al rechazar, anular o dejar vencer un pago pendiente.
7. **Adiciones y flores:** hay stock en `Inventario` sin uso; no hay stock en `TipoFlor`. No incluirlos en la Fase 1, pero dejar la arquitectura preparada.
8. **Endpoint legado:** puede ser una vía alternativa para crear pedidos “pagados” sin pasar por Wompi. Debe deshabilitarse o restringirse a administración.
9. **Pruebas:** no existen pruebas automatizadas de stock, checkout ni webhook.

## 3. Reglas de negocio propuestas

1. **`disponible` es control manual del administrador.** Si es `false`, el ramo no se vende aunque tenga stock. No se modifica automáticamente al agotarse.
2. **`stock` es inventario físico no vendido.** `null` = ilimitado. Un número `>= 0` = unidades físicas. El stock reservado sigue siendo parte de `stock`; lo que baja al pagar es el stock físico vendido.
3. **Disponibilidad efectiva:** `disponible == true && (stock == null || stock - reservadoActivo > 0)`.
4. **Stock vendible:** `stockVendible = stock - SUM(reservas ACTIVAS no vencidas)`. Si `stock == null`, es ilimitado.
5. **Reserva al iniciar el pago, no al agregar al carrito.** Agregar al carrito no compromete inventario. El inventario se reserva al confirmar el inicio de pago con Wompi.
6. **Vencimiento inicial de reserva:** 30–60 minutos, configurable (se propone **45 minutos**). Una reserva vencida se libera automáticamente. El tiempo debe cubrir el proceso de pago y la recepción del webhook.
7. **Consumo al pago aprobado:** al confirmar pago, la reserva pasa a `CONSUMIDA` y se descuenta `stock` una sola vez. Si `stock` es `null`, no se descuenta.
8. **Pago rechazado, anulado o con error definitivo:** liberar la reserva. Si el evento es solo “pendiente”, mantener la reserva hasta que se apruebe, rechace o venza.
9. **Pago aprobado tarde (después del vencimiento):** intentar consumir stock disponible en ese momento; si ya no hay, **no sobrevender**: registrar el pedido como pagado y marcarlo para **revisión/reembolso** con alerta al administrador.
10. **Un pedido puede reintentar el pago.** Repetir “iniciar pago” sobre el mismo pedido pendiente no debe crear reservas duplicadas ni descontar dos veces. Se reutiliza/renueva la reserva del pedido.
11. **Administrador y reservas:** no puede fijar `stock` por debajo de las unidades reservadas activas; si marca `disponible = false`, oculta nuevas ventas del catálogo, pero las reservas ya creadas no se cancelan automáticamente y el administrador debe gestionarlas (honrarlas o contactar al cliente).
12. **Cancelación de pedido:** si el pedido tiene pago aprobado y se cancela, el stock **no** se repone automáticamente; se ofrece al administrador la acción explícita “reponer stock” cuando corresponda (por ejemplo, devolución o cancelación antes de preparar). Si se repone, queda auditado.
13. **Alcance Fase 1:** stock sobre `Ramo`. Los ramos personalizados no consumen stock de `Ramo`; si el negocio decide limitar flores o adiciones, va en Fase 2.
14. **Ilimitado vs. cero:** `stock = null` significa “siempre disponible” (si `disponible = true`). `stock = 0` significa agotado.

## 4. Diseño técnico propuesto (Fase 1)

### 4.1 Modelo de datos nuevo

Crear entidad `ReservaStock` (tabla `reserva_stock`):

| Campo | Tipo | Notas |
|---|---|---|
| `id` | Long / UUID | Llave primaria. |
| `pedido` | ManyToOne `Pedido` | `pedido_id`, no nulo. |
| `ramo` | ManyToOne `Ramo` | `ramo_id`, no nulo. |
| `cantidad` | Integer | `> 0`. |
| `estado` | Enum `EstadoReserva` | `ACTIVA`, `CONSUMIDA`, `LIBERADA`, `EXPIRADA`. |
| `fechaCreacion` | Instant | Auditoría. |
| `fechaExpiracion` | Instant | Se calcula con `ahora + ttl`; se renueva al reintentar pago. |
| `fechaResolucion` | Instant nullable | Cuándo se consumió/liberó/expiró. |
| `motivo` | String nullable | “pago rechazado”, “creación de pago fallida”, “vencimiento”, “revisión por stock tardío”, etc. |
| `version` | Long / `@Version` | Control optimista adicional. |

- Restricción única `(pedido_id, ramo_id)`: una sola reserva por pedido y ramo. Si el cliente reintenta el pago, se reutiliza la fila (se renueva la fecha) o se reactiva solo si procede; evita duplicados.
- Índices: `(estado, fecha_expiracion)` para el job de vencimiento; `(ramo_id, estado)` para calcular reservado.
- En `Pedido`, agregar campos de control: `requiereRevision` (boolean, default `false`) y `notaRevision` (texto nullable) o equivalentes. Alternativa: estado adicional de revisión; preferir campos explícitos para no romper la máquina de estados de entrega existente. El pedido sigue siendo “pagado”, pero se muestra alerta en admin.
- En `Ramo`, no cambiar el significado de `stock`; el stock vendible se calcula con las reservas activas.

> Base de datos: hoy el proyecto usa `ddl-auto=update`. Para producción es preferible adoptar Flyway o Liquibase y ejecutar la migración de `reserva_stock` y columnas nuevas de forma versionada. Si se mantiene `update` para la entrega inmediata, preparar igualmente el script SQL para ambientes productivos.

### 4.2 Cálculo de disponibilidad y validaciones

- **Repositorio de reservas:** consulta de suma de `cantidad` con `estado = ACTIVA` y `fechaExpiracion > ahora` para un `ramoId` (o para varios, agrupada).
- **Catálogo/listado:** consultar ramos con `disponible = true` y excluir aquellos con `stock` no nulo y sin unidades vendibles (`stock - reservadoActivo <= 0`). Para no hacer N+1, usar consulta con subconsulta/`left join` agregada o cargar reservas activas por lote. Devolver en el DTO:
  - `disponible`: disponibilidad efectiva (para mostrar compra),
  - `stock`: valor original (nullable) o `stockVendible` si el frontend necesita limitar cantidades; decidir un solo contrato y documentarlo.
  - Para el catálogo público se puede devolver `disponible` + `stockVendible` (nullable = ilimitado), sin exponer datos sensibles.
- **Detalle:** si el ramo está agotado, devolver el producto con estado agotado (o 404/409 según el contrato actual), pero no permitir agregar ni pagar.
- **Creación de pedido Wompi:** validar contra la base con bloqueo de fila (ver 4.3), no confiar en lo que envía el frontend.

### 4.3 Iniciar pago con Wompi (reserva atómica)

Aplica a `crearPedidoPendiente` / endpoint `iniciar-rapido` y a cualquier inicio de pago que compre ramos predefinidos. Secuencia recomendada:

1. Autenticar/identificar al cliente y cargar el pedido pendiente. Si el pedido ya está pagado, rechazar o devolver el estado sin tocar stock.
2. Agrupar los ítems de ramos por `ramoId` y sumar cantidades. Ordenar los IDs de forma ascendente para evitar interbloqueos.
3. Abrir una transacción corta:
   - Bloquear el `Pedido` (`PESSIMISTIC_WRITE`) para serializar reintentos.
   - Para cada ramo, bloquear la fila `Ramo` (`SELECT ... FOR UPDATE`, orden ascendente).
   - Comprobar `disponible == true`.
   - Calcular `reservadoActivo` (reservas `ACTIVA` no vencidas).
   - Comprobar `stock == null || stock - reservadoActivo >= cantidadSolicitada`. Si no hay suficiente, lanzar `StockInsuficienteException` con detalle por ramo (`ramoId`, `nombre`, `solicitado`, `stockVendible`) y hacer rollback.
   - Crear o reactivar la reserva `(pedido, ramo)` con `cantidad` agrupada, `estado = ACTIVA` y nueva `fechaExpiracion`. Si existía una reserva `ACTIVA`, actualizar cantidad/fecha; si estaba `LIBERADA`/`EXPIRADA`, reactivar; si estaba `CONSUMIDA`, no hacer nada (el pedido ya consumió stock).
   - Confirmar la transacción.
4. **Fuera de la transacción**, llamar a Wompi para crear la transacción/sesión de pago. No mantener transacciones de base de datos abiertas durante llamadas HTTP externas.
5. Si la llamada a Wompi falla: invocar un servicio de liberación que pase las reservas `ACTIVA` del pedido a `LIBERADA` (idempotente). Si esa liberación también falla, el job de vencimiento las liberará al expirar.
6. Responder al frontend con la URL/checkout de Wompi o el error `409 STOCK_INSUFICIENTE` / `503` según corresponda.

**Concurrencia:** el bloqueo de la fila `Ramo` en una transacción corta es el punto de serialización: dos compras simultáneas de la última unidad se atienden una después de otra; la segunda ve el stock vendible actualizado y recibe conflicto. Si se prefiere, se puede usar un `UPDATE` condicional atómico, pero el bloqueo explícito es más fácil de entender y auditar. No usar `Math.max(0, stock - cantidad)` para ocultar faltantes.

**Idempotencia del inicio de pago:** si el mismo pedido vuelve a llamar al endpoint, no debe crear una segunda reserva ni duplicar la cantidad. Con la restricción única `(pedido_id, ramo_id)` y el bloqueo del pedido, se reutiliza la reserva existente y se renueva el vencimiento si sigue `ACTIVA`; si ya está `CONSUMIDA`, devolver el estado actual o error de pedido ya pagado.

### 4.4 Consumir/liberar reservas desde el webhook

El webhook actual (`WompiService.procesarWebhook`) debe refactorizarse junto con esta corrección. Reglas:

1. **Idempotencia de eventos:** registrar cada evento/transacción procesada en una tabla `evento_wompi` (o equivalentes: `event_id` único, `transaction_id` único, `pedido_id`, `estado`, `payload` mínimo, `procesado_en`) y procesar dentro de una transacción. Si el evento o la transacción ya fueron aplicados, responder `200 OK` sin sumar `montoPagado` ni tocar stock. Verificar la firma con la clave de eventos antes de procesar; rechazar eventos inválidos.
2. **Validaciones del pago:** confirmar referencia → pedido, monto positivo, moneda `COP`, que el monto no exceda lo pendiente y que el estado de la transacción sea coherente. No confiar solo en el cuerpo del webhook.
3. **Pago aprobado (total o abono):**
   - Bloquear el pedido.
   - Si es un abono parcial y no completa el total, actualizar el pago de forma idempotente y mantener/renovar reservas según la regla de negocio; en Fase 1, el flujo de ramos predefinidos normalmente es pago completo. No consumir stock hasta que el pedido quede pagado en su totalidad, salvo decisión expresa del negocio.
   - Si completa el pago: para cada reserva del pedido, en orden de `ramoId`:
     - Bloquear `Ramo` y la reserva.
     - Si la reserva está `ACTIVA` y no vencida: marcarla `CONSUMIDA`, descontar `stock` una sola vez (si no es `null`).
     - Si está `EXPIRADA`/`LIBERADA`: intentar crear/consumir una reserva nueva con el stock vendible actual. Si hay stock, consumir y descontar; si no hay, **no descontar ni dejar stock negativo**, marcar `Pedido.requiereRevision = true` y `notaRevision = "Pago aprobado sin stock disponible"`.
     - Si ya está `CONSUMIDA`: no hacer nada (idempotencia).
   - Actualizar estado del pago y `montoPagado`; pasar el pedido al estado que corresponda según la lógica actual (`EN_PREPARACION` o el que use el flujo Wompi) sin duplicar montos.
4. **Pago rechazado, anulado o error definitivo:** pasar reservas `ACTIVA` del pedido a `LIBERADA` (no modificar `stock`, porque la reserva no lo había descontado); registrar motivo. Si el cliente puede reintentar, se creará/reactivará la reserva en el siguiente intento. Un estado “pendiente” no libera la reserva; se deja vencer.
5. **Concurrencia webhook vs. vencimiento:** bloquear la reserva (`PESSIMISTIC_WRITE`). Si el job de vencimiento ya la pasó a `EXPIRADA`, el webhook entra por la rama de pago tardío. Si el webhook la pasó a `CONSUMIDA`, el job la ignora.
6. **Devolver siempre 200** para eventos válidos ya procesados (evita reintentos infinitos de Wompi); usar errores 4xx/5xx solo cuando corresponda y sea seguro reintentar.
7. **Auditoría:** guardar transición de estados, monto aplicado y motivo de revisión; logs sin datos sensibles.

### 4.5 Vencimiento automático de reservas

- Job programado de Spring (`@Scheduled(fixedDelay = ...)`, por ejemplo cada 5 minutos) que busque reservas `ACTIVA` con `fechaExpiracion <= ahora`.
- Para cada una, en transacción corta: bloquear la reserva, verificar que siga `ACTIVA`, pasar a `EXPIRADA`, registrar `fechaResolucion` y motivo. No modificar `stock` (la reserva nunca lo descontó).
- Debe ser idempotente y tolerante a ejecuciones solapadas (una reserva ya `EXPIRADA` no se vuelve a procesar).
- Considerar zona horaria UTC (`Instant`) en base de datos, backend y frontend.
- El job no reemplaza la liberación inmediata al fallar la creación del pago ni al rechazo; es la red de seguridad.
- Al calcular stock vendible, ignorar reservas activas ya vencidas aunque el job aún no las haya marcado, para no bloquear ventas por un retraso del job.

### 4.6 Efecto en catálogo, carrito y frontend

- **API de catálogo/disponibilidad:** incluir disponibilidad efectiva y `stockVendible` en los DTO; no cachear respuestas de stock. Configurar `Cache-Control: no-store` en catálogo, detalle y disponibilidad; en Cloudflare, hacer bypass de caché para `/api/*`. El HTML y los assets estáticos sí pueden cachearse.
- **`CatalogoPublico.vue` / `ProductCard.vue`:** ocultar o marcar “Agotado” según `disponibleEfectivo`; no mostrar botón de compra si no hay stock.
- **`ProductDetailModal.vue`:** deshabilitar agregar cuando `disponibleEfectivo` sea falso; mostrar “Agotado” y no permitir cantidad mayor a `stockVendible` (si es numérico).
- **`cart.store.ts` y `ContCartInterno.vue` / `CarritoLateral.vue`:** antes de iniciar pago, revalidar contra el backend; si algún ramo quedó agotado o cambió disponibilidad, mostrar mensaje claro, resaltar el ítem y permitir quitarlo o ajustar cantidad. No confiar en el stock cacheado del navegador. Mantener el formulario y los datos del cliente.
- **Ramo personalizado:** no usar stock de `Ramo`; validar solo lo que corresponda a su flujo. No bloquearlo por stock de ramos predefinidos.
- **Panel admin:** al editar un ramo, validar `stock` entero `>= 0` o vacío (ilimitado); rechazar valores menores al total reservado activo; mostrar “stock total / reservado / vendible” para evitar confusión. Mostrar pedidos con `requiereRevision` en una sección o alerta con acción para contactar/reembolsar.
- **Página de resultado de pago (`pago/resultado.vue`):** no mostrar “pago exitoso” solo por parámetros de URL; consultar el estado real del pedido en el backend (y considerar que el webhook puede llegar con segundos de retraso).
- **Manejo de errores:** `409 STOCK_INSUFICIENTE` con cuerpo estructurado (lista de ramos afectados); el frontend muestra un mensaje en español y refresca el catálogo/carrito.
- **Caché del cliente:** `ramo.service` tiene caché; invalidar o revalidar después de un conflicto de stock y al abrir el carrito.

### 4.7 Respuestas y contratos propuestos

- `POST /api/pagos/wompi/iniciar-rapido` (y equivalente de inicio de pago):
  - `409 Conflict` si no hay stock:
    ```json
    {
      "codigo": "STOCK_INSUFICIENTE",
      "mensaje": "Algunos ramos ya no están disponibles en la cantidad solicitada.",
      "detalles": [
        { "ramoId": 12, "nombre": "Ramo Eterno Premium", "solicitado": 2, "disponible": 0 }
      ]
    }
    ```
  - `200/201` con la URL de pago cuando la reserva se creó correctamente.
- `GET` de catálogo/detalle: agregar `disponibleEfectivo` (boolean) y `stockVendible` (Integer nullable; `null` = ilimitado) sin romper los campos actuales. Ajustar DTOs y frontend de forma coordinada.
- Webhook Wompi: mantener la URL y el esquema de firma actuales (`sha256(properties + timestamp + eventsKey)`); añadir idempotencia y validaciones internas. Responder `200` a duplicados.
- Endpoint legado `POST /api/pedidos`: deshabilitarlo o restringirlo a `ADMIN` y quitar la lógica de “marcar pagado y descontar stock” sin pago. No debe ser una vía alterna al checkout.

## 5. Pruebas y criterios de aceptación

### 5.1 Pruebas automatizadas mínimas

- **Repositorio/servicio de stock**
  - Catálogo excluye `stock = 0` aunque `disponible = true`.
  - Catálogo incluye `stock = null` (ilimitado) y `stock > 0`.
  - Reserva de la última unidad: dos hilos/transacciones concurrentes → exactamente una reserva exitosa, la otra recibe `StockInsuficiente`; stock nunca negativo.
  - Reintentar inicio de pago del mismo pedido no duplica reserva ni cantidad.
  - Vencimiento: reserva vencida no cuenta como vendible; job la pasa a `EXPIRADA` una sola vez; una segunda ejecución no hace nada.
  - Pago aprobado consume la reserva y descuenta `stock` exactamente una vez; `stock = null` no se modifica.
  - Pago rechazado libera la reserva y permite recomprar.
  - Pago aprobado después del vencimiento: consume si hay stock; si no hay, marca `requiereRevision` y no deja stock negativo.
  - Webhook duplicado con el mismo `event_id`/`transaction_id` no suma `montoPagado` ni descuenta dos veces.
  - Firma inválida, monto incorrecto, moneda incorrecta o referencia inexistente se rechazan sin cambiar stock ni pago.
  - Admin no puede bajar `stock` por debajo de reservas activas; `stock` negativo se rechaza en creación/edición.
- **Integración/API**
  - `iniciar-rapido` con ramo sin stock devuelve `409 STOCK_INSUFICIENTE` y no crea pago.
  - Creación de pago con Wompi fallida libera la reserva.
  - Catálogo/detalle devuelven disponibilidad actualizada después de reservar/consumir/liberar.
  - CORS y seguridad no se alteran por esta corrección; pruebas existentes siguen pasando.
- **Frontend**
  - El modal/detalle deshabilita compra con agotado; el carrito muestra el conflicto y permite corregir.
  - La página de resultado refleja el estado real del pedido, no solo la URL.
- **Regresión:** ejecutar suite backend existente (`mvn test`, referencia previa: 100 tests pasando) y `pnpm build`; añadir las pruebas nuevas antes de desplegar.

### 5.2 Pruebas manuales de aceptación

1. Configurar un ramo con `stock = 1`; dos clientes/pestañas intentan pagar a la vez → uno llega a Wompi, el otro ve “agotado/stock insuficiente”.
2. Iniciar pago, abandonar sin pagar y esperar el TTL → la reserva vence y la unidad vuelve a estar vendible.
3. Pagar y simular webhook duplicado → el pedido conserva el monto correcto y el stock se descuenta una sola vez.
4. Rechazar pago en sandbox → la unidad queda disponible y el pedido no figura como pagado.
5. Aprobar pago cuando la reserva ya venció y otro cliente compró la última unidad → el pedido queda pagado, sin stock negativo, y marcado para revisión/reembolso.
6. Editar stock desde admin con reservas activas → el sistema explica stock total, reservado y vendible; no permite inconsistencias.
7. Ramo personalizado sigue funcionando sin verse bloqueado por el stock de ramos predefinidos.
8. Revisar logs: sin datos de tarjeta, tokens ni contraseñas.

## 6. Archivos a modificar o crear

> Los nombres corresponden al backend en `backend-flp/src/main/java/flores/eternas/backend/` y al frontend en `frontend-flp/app/`. Verificar rutas y firmas sobre la base final (`origin/testing` + cambios locales preservados) antes de editar.

### Backend

- **Nuevos**
  - `model/ReservaStock.java`
  - `model/enums/EstadoReserva.java`
  - `repository/ReservaStockRepository.java`
  - `repository/EventoWompiRepository.java` y `model/EventoWompi.java` (idempotencia de webhook)
  - `exception/StockInsuficienteException.java`
  - Migración Flyway/Liquibase (o script SQL versionado) para `reserva_stock`, `evento_wompi` y columnas de revisión en `pedido`.
- **Modificados**
  - `model/Ramo.java` (relación con reservas si se modela; sin cambiar semántica de `stock`).
  - `model/Pedido.java` (`requiereRevision`, `notaRevision`).
  - `repository/RamoRepository.java` (consultas de disponibilidad efectiva/stock vendible; `@Lock(PESSIMISTIC_WRITE)` para reserva).
  - `services/PedidoService.java` (crear pedido pendiente resumido, eliminar/aislar descuento no atómico del flujo legado, asociar reservas).
  - `services/RamoService.java` (reemplazar `descontarStock` por operaciones atómicas o retirarlo; consultas de catálogo/disponibilidad; validaciones admin).
  - `services/WompiService.java` (idempotencia, validación de monto/moneda/estado, consumo/liberación de reservas, pago tardío).
  - `services/ReservaStockService.java` (nuevo o dentro de PedidoService; creación, consumo, liberación, vencimiento).
  - `controller/CatalogoController.java` (DTOs con disponibilidad efectiva).
  - `controller/WompiController.java` (respuesta 409 y manejo de errores).
  - `controller/PedidoController.java` (restringir/deshabilitar endpoint legado).
  - `dto/` de ramo/catálogo (campos nuevos).
  - `config/SecurityConfig.java` (si se restringe el endpoint legado).
  - `BackendApplication.java` o configuración de scheduling (`@EnableScheduling` si no está activo).
  - Job de vencimiento (`services/ReservaStockExpirationJob.java` o similar).
  - `exception/GlobalExceptionHandler` / manejador de errores (respuesta `STOCK_INSUFICIENTE`).
- **Pruebas**
  - `services/ReservaStockServiceTest.java`
  - `services/WompiServiceTest.java` (idempotencia, firma, montos, stock)
  - `repository/ReservaStockRepositoryTest.java`
  - Pruebas de concurrencia con `@DataJpaTest`/`@SpringBootTest` o Testcontainers si se dispone de Docker; si no, H2 con transacciones y pruebas de servicio.
  - Actualizar pruebas existentes de `PedidoService`, `RamoService`, `WompiService` que se vean afectadas.

### Frontend

- `stores/cart.store.ts`: revalidación previa al pago, manejo de 409 y limpieza de ítems agotados.
- `components/catalogo/ContCartInterno.vue`, `CarritoLateral.vue`: mensaje de stock insuficiente, refresco de carrito.
- `components/catalogo/CatalogoPublico.vue`, `ProductCard.vue`, `ProductDetailModal.vue`: usar disponibilidad efectiva y `stockVendible`; estados agotado.
- `services/ramo.service.ts`, `services/catalogo.service.ts` (si aplica): invalidación de caché tras conflicto; no asumir stock.
- `pages/flor/resumen-pedido.vue`: si el flujo usa ramos predefinidos, aplicar la misma validación; si es solo personalizado, no bloquear por stock de ramos.
- `pages/pago/resultado.vue`: verificar estado real del pedido, no solo query params.
- `pages/admin/...` o componente de ramos (`OpcionesSection.vue` u otro): validar stock `>= 0`/vacío, mostrar reservado/vendible, alertas de pedidos `requiereRevision`.
- Posible nuevo servicio de pedidos si no existe método para consultar estado real.

## 7. Orden de implementación sugerido

1. **Preparar base segura:** actualizar rama desde `origin/testing` preservando cambios locales; retirar log versionado; añadir migración/entidad y pruebas mínimas de reserva.
2. **Corregir webhook Wompi e idempotencia** (sin stock todavía): firma, evento único, monto/moneda, no duplicar `montoPagado`. Es prerrequisito para consumir stock de forma confiable.
3. **Implementar ReservaStock + servicio transaccional** (crear, consumir, liberar, vencer) con bloqueos y pruebas de concurrencia.
4. **Integrar en inicio de pago Wompi** (`iniciar-rapido` y equivalentes de ramos predefinidos), respuesta 409 y liberación si falla Wompi.
5. **Integrar en webhook** para consumir/liberar; pago tardío → revisión.
6. **Deshabilitar/restringir endpoint legado** y retirar el descuento no atómico.
7. **Ajustar catálogo/DTOs/admin** y luego el **frontend** (catálogo, carrito, detalle, resultado, admin).
8. **Pruebas completas y ensayo en sandbox** con los 8 casos manuales.
9. **Inventario real antes de salir a producción:** contar físicamente los ramos, fijar `stock` real y `disponible` correcto; los pedidos históricos no sirven para reconstruir el stock actual porque el flujo Wompi anterior no lo descontaba.
10. **Despliegue controlado:** configurar TTL, job, alertas y revisar `requiereRevision` durante los primeros días.

## 8. Fuera de alcance / Fase 2

- Stock de adiciones (`Inventario`) y descuento al comprar un ramo o un personalizado.
- Stock de flores individuales (`TipoFlor`) o disponibilidad por color/tipo.
- Lotes, caducidad, proveedores, órdenes de compra, código de barras, múltiples sedes.
- Reposición automática de stock al cancelar pedidos pagados (Fase 1 solo acción manual auditada).
- SEO, migración de imágenes a R2 y despliegue: ver [`plan-economico-despliegue-seo.md`](./plan-economico-despliegue-seo.md).

## 9. Criterios de terminado

- [ ] No se puede pagar un ramo sin disponibilidad efectiva ni más unidades que el stock vendible.
- [ ] Dos compras simultáneas de la última unidad: una sola reserva exitosa.
- [ ] Reserva vence y libera automáticamente; reintento de pago no duplica reserva.
- [ ] Pago aprobado descuenta stock exactamente una vez; webhook duplicado no altera montos ni stock.
- [ ] Pago rechazado/anulado libera reserva; pago tardío sin stock marca revisión sin stock negativo.
- [ ] Catálogo, detalle y carrito reflejan disponibilidad actualizada; API de stock sin caché.
- [ ] Admin no puede fijar stock por debajo de reservas activas; alertas de revisión visibles.
- [ ] Endpoint legado no permite crear pedidos “pagados” sin pago.
- [ ] Pruebas automatizadas nuevas y suite existente en verde; `pnpm build` correcto.
- [ ] Inventario real auditado y cargado antes de abrir ventas.
