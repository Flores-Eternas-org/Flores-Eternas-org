# Plan de consumo automático de insumos y unidades métricas — Fase 2

> Documento interno de planificación para Flores Eternas LP.
> Fecha: 2026-12-29. Documento derivado del plan de corrección de stock (Fase 1).
> Este documento no modifica código; es el plano para implementar la Fase 2. No hacer `git commit` ni `git push` sin orden expresa.

## 1. Resumen ejecutivo

La Fase 1 implementó control de stock con reservas transaccionales únicamente para `Ramo` (ramos terminados del catálogo). La Fase 2 extiende el control al inventario de insumos y adiciones (`Inventario`) y agrega reglas de consumo configurables para que, al vender un ramo de catálogo o un ramo personalizado, se reserven y descuenten automáticamente los insumos utilizados: cintas, papel, moños, etc.

La solución incluye:

1. **Unidades de medida y cantidades fraccionarias** en `Inventario` (`m`, `cm`, `g`, `kg`, `unidad`, etc.).
2. **Recetas configurables de consumo** por tipo de flor, por ramo de catálogo, base de ramo personalizado y por adición.
3. **Reservas de insumos** con el mismo ciclo de vida que las reservas de ramos: reservar al crear el pedido, consumir al confirmar el pago completo, liberar si se rechaza o cancela, y expirar por TTL.
4. **Validación de disponibilidad** de insumos en la creación del pedido, en la revalidación previa al pago y en la administración.
5. **Interfaz de administración** para configurar unidades, recetas y stock reservado/vendible, y **flujo cliente** para mostrar disponibilidad y conflictos de insumos.

No se implementa un módulo de producción ni órdenes de compra. `Ramo.stock` sigue representando ramos terminados; además, al vender un ramo se descontarán los insumos de su receta.

## 2. Estado actual y limitaciones

### 2.1 Inventario

- `Inventario` (`backend-flp/src/main/java/flores/eternas/backend/model/Inventario.java`) contiene `nombreInventario`, `descripcionInventario`, `stock` (`Integer`), `precioCosto`, `estado` y `categoria`.
- No existe campo de unidad de medida ni forma de expresar stock fraccionario.
- `InventarioService.crear()` no asigna `estado`; si se crea desde el admin sin ese campo, el registro queda con `estado = null`. Como `/api/flores/adiciones` filtra por `Estado.DISPONIBLE`, los ítems nuevos pueden no aparecer como adiciones disponibles.
- El stock de inventario no se reserva ni se descuenta en ningún flujo de pedido.

### 2.2 Ramos y flores

- `TipoFlor` no tiene stock ni receta de consumo.
- `DetalleRamo` relaciona un `Ramo` con `TipoFlor`, `ColorFlor` y `cantidad`.
- `DetalleAnadido` existe en el modelo (`ramo`, `inventario`, `cantidad`), pero no se usa en el flujo actual de pedidos.
- La Fase 1 controla el stock de `Ramo` con `ReservaStock`, `ReservaStockService`, `EstadoReserva` y expiración programada.

### 2.3 Flujo de pedidos y adiciones

- En pedidos de catálogo, el frontend envía `items` con ramos y cantidades. Solo se controla el stock del ramo terminado.
- En pedidos personalizados, el frontend envía `flores`/`floresPersonalizadas` y `adiciones`/`adicionesPersonalizadas`.
- Las adiciones seleccionadas se guardan como JSON informativo en `DetallePedido.adicionesJson`; no descuentan stock.
- Las cotizaciones y pedidos pueden crearse desde `PedidoService.crearPedidoPendiente`, `PedidoService.crearPedidoPersonalizadoPendiente` y el flujo legado `CrearPedidoRequest`.
- El pago se confirma mediante Wompi (`WompiService`), donde la Fase 1 consume las reservas de ramos.

### 2.4 Consecuencias

- Se puede vender un ramo personalizado o adición aunque no haya cinta, papel o moños suficientes.
- El stock de inventario queda desactualizado y no refleja el consumo real.
- No hay forma de saber cuánto insumo consume cada tipo de flor, cada ramo o cada adición.
- La capacidad de prometer un ramo depende solo de flores/ramos, no de los insumos necesarios para armarlo.

## 3. Decisiones funcionales confirmadas

| Tema | Decisión |
|---|---|
| Momento del descuento | Los insumos se reservan al crear el pedido y se descuentan definitivamente cuando Wompi confirma el pago completo. |
| Pagos rechazados, cancelados o abandonados | Se liberan las reservas de ramos e insumos. Las reservas abandonadas expiran por TTL. |
| Pago tardío sin stock | No se permite stock negativo; el pedido se marca con `requiereRevision = true` y una nota que indique los insumos faltantes. |
| Unidad de medida | Cada ítem de `Inventario` tiene su propia unidad de medida. |
| Unidades discretas | `UNIDAD`, `PAR` y `HOJA` usan cantidades enteras. |
| Unidades métricas | `METRO`, `CENTIMETRO`, `GRAMO`, `KILOGRAMO`, `MILILITRO`, `LITRO` y `ROLLO` permiten hasta 3 decimales. |
| Reglas de consumo | Configurables por `TipoFlor`, por `Ramo` de catálogo, base de ramo personalizado y por adición. |
| Adición con receta | Si una adición tiene una receta activa, se consumen los insumos de la receta y no el stock propio de la adición. |
| Adición sin receta | Se descuenta su propio stock en proporción 1:1 con la cantidad pedida. |
| Stock ilimitado | `Inventario.stock == null` significa ilimitado; no genera reservas ni conflictos. |
| Conversión de unidades | No hay conversión automática entre unidades; cada receta usa la unidad del insumo configurado. |

### 3.1 Operación de ramos de catálogo

`Ramo.stock` continúa representando unidades vendibles/terminadas del ramo. Al confirmarse el pago de un pedido de catálogo se descuenta el stock del ramo (comportamiento de Fase 1) y, además, se descuentan los insumos definidos por su receta fija y por las flores de `DetalleRamo`. No existe en esta fase un módulo de producción que descuente insumos al fabricar stock de ramos.

## 4. Modelo de datos propuesto

### 4.1 `Inventario`

Cambios:

- Agregar `unidadMedida`:
  - tipo enum `UnidadMedida` en `model/enums/UnidadMedida.java`;
  - almacenar como `STRING`;
  - obligatorio, con valor por defecto `UNIDAD`.
- Cambiar `stock` de `Integer` a `BigDecimal` con precisión `(12,3)`.
- Mantener `stock == null` como ilimitado.
- Exponer en `InventarioDTO` y en el frontend:
  - `unidadMedida`;
  - `stock` (`BigDecimal`);
  - `stockReservado` (`BigDecimal`);
  - `stockVendible` (`BigDecimal`);
  - `disponibleEfectivo` (`boolean`).
- Corregir `InventarioService.crear()` para asignar `estado = DISPONIBLE` por defecto.
- Validar que el stock sea no negativo y que las unidades discretas no tengan fracciones.
- En `InventarioService.actualizar()`:
  - no permitir dejar el stock total por debajo del stock reservado activo;
  - no permitir cambiar `unidadMedida` si el ítem tiene recetas activas o reservas activas, para evitar reinterpretar cantidades.

Valores de `UnidadMedida`:

```text
UNIDAD, PAR, HOJA,
METRO, CENTIMETRO, GRAMO, KILOGRAMO, MILILITRO, LITRO, ROLLO
```

### 4.2 `ConsumoEstandar`

Nueva entidad `model/ConsumoEstandar.java` y repositorio `repository/ConsumoEstandarRepository.java`.

Campos propuestos:

| Campo | Tipo | Descripción |
|---|---|---|
| `id` | `Long` | Identificador. |
| `inventarioInsumo` | `Inventario` (FK obligatoria) | Insumo cuyo stock se descuenta. |
| `tipoFlor` | `TipoFlor` (FK opcional) | Ámbito: consumo por unidad de flor. |
| `ramo` | `Ramo` (FK opcional) | Ámbito: consumo fijo por ramo de catálogo. |
| `inventarioAdicion` | `Inventario` (FK opcional) | Ámbito: receta de una adición. |
| `basePersonalizado` | `Boolean` | Ámbito: consumo base por ramo personalizado. |
| `cantidad` | `BigDecimal(12,3)` | Cantidad de insumo consumida, en la unidad del insumo. |
| `descripcion` | `String` | Descripción opcional para el administrador. |
| `activo` | `Boolean` | Permite desactivar una regla sin eliminarla. |

Reglas:

- Debe existir exactamente un ámbito por fila: `tipoFlor`, `ramo`, `inventarioAdicion` o `basePersonalizado = true`.
- Validar esta condición en `ConsumoEstandarService`, no solo en base de datos.
- Evitar duplicados de `(ámbito, referencia, inventarioInsumo)`.
- La unidad de `cantidad` siempre es la `unidadMedida` del `inventarioInsumo`.
- `cantidad` debe ser mayor que cero.
- Los insumos consumidos deben estar activos/disponibles para poder reservarse.

### 4.3 `ReservaInsumo`

Nueva entidad `model/ReservaInsumo.java` y repositorio `repository/ReservaInsumoRepository.java`, siguiendo el patrón de `ReservaStock`.

Campos propuestos:

| Campo | Tipo | Descripción |
|---|---|---|
| `id` | `Long` | Identificador. |
| `pedido` | `Pedido` (FK) | Pedido que origina la reserva. |
| `inventario` | `Inventario` (FK) | Insumo reservado. |
| `cantidad` | `BigDecimal(12,3)` | Cantidad reservada. |
| `estado` | `EstadoReserva` | `ACTIVA`, `CONSUMIDA`, `LIBERADA`, `EXPIRADA`. |
| `fechaCreacion` | `Instant` | Fecha de creación. |
| `fechaExpiracion` | `Instant` | Fecha de vencimiento. |
| `fechaResolucion` | `Instant` | Fecha de consumo, liberación o expiración. |
| `motivo` | `String` | Motivo de liberación/expiración. |

Restricciones y consultas:

- Restricción única `(pedido_id, inventario_id)`.
- Consulta de reservas activas por insumo.
- Suma de cantidades activas por insumo.
- Búsqueda de reservas vencidas.
- Consultas con `PESSIMISTIC_WRITE` para reservar, consumir, liberar y expirar.
- Se reutiliza `EstadoReserva` para mantener consistencia con Fase 1.

### 4.4 Relación con `DetallePedido.adicionesJson`

No se modifica el formato JSON de adiciones por ahora. `adicionesJson` sigue siendo útil para mostrar el pedido y conservar el histórico. El consumo real queda auditado en `ReservaInsumo`, que guarda la cantidad solicitada por pedido e insumo, incluso después de consumida o liberada.

No se reutiliza `DetalleAnadido`; queda intacto para compatibilidad.

## 5. Migración de base de datos

El proyecto usa `spring.jpa.hibernate.ddl-auto=${DDL_AUTO:update}` y no usa Flyway/Liquibase.

- Hibernate podrá crear las tablas nuevas (`consumo_estandar`, `reserva_insumo`) con `ddl-auto=update`.
- Hibernate **no garantiza** cambiar una columna `integer` existente a `numeric(12,3)` en PostgreSQL. Por eso se debe incluir y ejecutar un script SQL manual antes de desplegar la aplicación actualizada.

Script propuesto (`docs/sql/fase2-inventario-unidades.sql`):

```sql
ALTER TABLE inventario
    ALTER COLUMN stock TYPE NUMERIC(12,3)
    USING stock::numeric;

ALTER TABLE inventario
    ADD COLUMN IF NOT EXISTS unidad_medida VARCHAR(30) NOT NULL DEFAULT 'UNIDAD';
```

Consideraciones:

- Los registros existentes quedan con unidad `UNIDAD` y su stock entero convertido a decimal.
- Los valores `NULL` de stock se conservan como ilimitados.
- En tests con H2, Hibernate crea el esquema desde cero; el script es para entorno PostgreSQL existente.
- Hacer respaldo de la tabla `inventario` antes de ejecutar la migración en producción.
- Verificar después de migrar que el endpoint de inventario serializa `stock` y `unidadMedida` correctamente.

## 6. Cálculo de consumo

Crear `services/ConsumoEstandarService.java` con la lógica de negocio para:

1. Obtener reglas activas por ámbito.
2. Calcular los insumos requeridos por un pedido.
3. Agrupar cantidades por `inventarioId`.
4. Determinar disponibilidad efectiva.
5. Validar y guardar reglas desde administración.

### 6.1 Fórmula general

El cálculo se hace sobre el pedido completo antes de reservar. El resultado es un mapa:

```text
inventarioId -> cantidad total requerida (BigDecimal)
```

Los insumos con reglas duplicadas para distintos ítems se acumulan en una sola cantidad antes de reservar.

### 6.2 Ramo de catálogo

Para cada unidad de cada ramo pedido:

1. Sumar la receta fija del ramo (`ConsumoEstandar.ramo = ramo.id`).
2. Por cada `DetalleRamo` del ramo, sumar:
   - `detalle.cantidad × regla.tipoFlor.cantidad` para cada regla activa de ese `TipoFlor`.
3. Multiplicar todo por la cantidad de ramos solicitada.

Si un ramo no tiene receta ni sus flores tienen reglas, no consume insumos.

### 6.3 Ramo personalizado

Por cada ramo personalizado:

1. Sumar la receta base de ramo personalizado (`basePersonalizado = true`).
2. Por cada flor seleccionada (`floresPersonalizadas` o `flores` del flujo legado):
   - sumar `cantidadFlor × regla.tipoFlor.cantidad`.
3. Por cada adición seleccionada:
   - si existe al menos una regla activa con `inventarioAdicion = adicion.id`, consumir los insumos de esas reglas;
   - si no existe receta para la adición, consumir `cantidadAdicion` unidades del propio `inventario` de la adición.

Las adiciones se consumen por cada ramo personalizado que las incluya. Si el modelo de pedido actual agrupa las adiciones por detalle, aplicar la cantidad correspondiente al detalle del que forman parte.

### 6.4 Ejemplos

- `TipoFlor = Rosa`: 0.25 m de cinta y 0.10 m de papel por unidad.
- `Ramo = Ramo Premium`: 1.5 m de cinta y 2 hojas de papel por ramo, además del consumo por sus flores.
- `Base personalizada`: 1.0 m de cinta y 1 hoja de papel por ramo personalizado.
- `Adición = Moño`: si tiene receta `0.5 m de cinta`, se consumen 0.5 m de cinta por moño y no se descuenta el stock de `Moño`.
- `Adición = Tarjeta`: sin receta, se descuenta 1 unidad de `Tarjeta` por tarjeta solicitada.
- `Cinta`: si se vende como adición directa sin receta, se descuenta la cantidad de metros pedida.

### 6.5 Disponibilidad efectiva

- Para un insumo sin reservas ni recetas, `disponibleEfectivo = stock == null || stockVendible > 0`.
- Para una adición con receta, su disponibilidad depende de los insumos de la receta, no de su propio stock.
- Para una adición sin receta, depende de su propio `stockVendible`.
- Para el catálogo de ramos, si se implementa la validación por receta en esta fase, `disponibleEfectivo` del ramo debe considerar también los insumos necesarios. Si se deja para una iteración posterior, el backend seguirá validando al crear el pedido y devolverá 409.

## 7. Reservas, consumo y liberación

### 7.1 Creación del pedido

En `PedidoService`:

1. Calcular los insumos requeridos por el pedido.
2. Ordenar los IDs de ramos e insumos antes de bloquear para evitar deadlocks.
3. Reservar primero el stock de ramos (flujo Fase 1) y luego los insumos, todo dentro de la misma transacción.
4. Para cada insumo requerido:
   - si `stock == null`, no reservar ni consumir;
   - bloquear el registro de inventario con `PESSIMISTIC_WRITE`;
   - calcular `stockVendible = stock - SUM(reservas activas vigentes)`;
   - si `stockVendible < cantidadRequerida`, agregar detalle de conflicto;
   - si hay conflictos, revertir la transacción completa (también las reservas de ramos);
   - si no hay conflictos, crear/actualizar `ReservaInsumo` activa con vencimiento alineado al TTL de reservas de ramos.
5. Si ocurre cualquier error, el pedido y sus reservas no deben quedar persistidos parcialmente.

### 7.2 Confirmación del pago

En `WompiService` y servicios de reserva:

1. Confirmar pago completo.
2. Consumir reservas de ramos (Fase 1).
3. Consumir reservas de insumos:
   - bloquear reservas e inventario en orden determinista;
   - descontar `ReservaInsumo.cantidad` de `Inventario.stock` (si no es ilimitado);
   - marcar reserva como `CONSUMIDA`.
4. Si el pago es tardío y ya no hay stock de algún insumo:
   - no dejar stock negativo;
   - no consumir parcialmente de forma silenciosa;
   - marcar el pedido con `requiereRevision = true`;
   - agregar a `notaRevision` el detalle de los insumos faltantes y sus cantidades.

### 7.3 Pago rechazado, anulado o cancelado

- Liberar reservas de ramos e insumos.
- Marcar reservas como `LIBERADA`.
- Registrar motivo.
- Asegurar que `liberarSiFueCreado()` en `WompiController` libere ambos tipos de reserva si falla la iniciación del pago.

### 7.4 Expiración por TTL

- Extender `ReservaStockExpirationJob` o crear un job equivalente que también expire `ReservaInsumo`.
- Una reserva vencida deja de contar para `stockVendible`.
- El job debe ser seguro ante ejecuciones concurrentes y no debe liberar reservas ya consumidas.

### 7.5 Pago parcial

- Al reintentar con pago parcial, renovar el TTL de reservas de ramos e insumos en la misma operación.
- Mantener la idempotencia existente por `(pedido_id, ramo_id)` y aplicar el mismo criterio a `(pedido_id, inventario_id)`.

### 7.6 Cancelación administrativa

- Revisar `PedidoService.actualizarEstadoPedido`.
- Si el estado cambia a `CANCELADO`, liberar reservas activas de ramos e insumos.
- Si el pedido ya había consumido stock, no reponer automáticamente insumos ni ramos salvo decisión funcional futura; mantener el criterio actual de Fase 1.

## 8. API y validaciones

### 8.1 Conflictos de stock

Extender `StockInsuficienteException.DetalleStockInsuficiente` para soportar ambos recursos manteniendo compatibilidad con el JSON actual:

- `recurso`: `"RAMO"` o `"INSUMO"`;
- `ramoId`: presente para conflictos de ramo;
- `inventarioId`: presente para conflictos de insumo;
- `nombre`: nombre del ramo o insumo;
- `solicitado` y `disponible`: cantidades numéricas;
- `unidadMedida`: presente para insumos, opcional para ramos.

El código de error sigue siendo `STOCK_INSUFICIENTE` con HTTP 409.

### 8.2 Endpoint de revalidación pública

Agregar un endpoint de solo lectura, por ejemplo:

```http
POST /api/catalogo/validar-stock
```

Características:

- Recibe el mismo subconjunto de datos del pedido que se usa para iniciar el pago: ramos, flores personalizadas, adiciones y cantidades.
- No crea pedido ni reservas.
- Calcula conflictos agregados de ramos e insumos usando la misma lógica del backend.
- Devuelve un resultado similar a:

```json
{
  "disponible": false,
  "conflictos": [
    {
      "recurso": "INSUMO",
      "inventarioId": 12,
      "nombre": "Cinta satén",
      "solicitado": 2.5,
      "disponible": 1.25,
      "unidadMedida": "METRO"
    }
  ]
}
```

- Agregar la ruta a `SecurityConfig` como pública si se expone sin autenticación.
- La validación definitiva y atómica sigue ocurriendo al crear el pedido y al reservar.

### 8.3 API administrativa de recetas

Endpoints bajo `/api/admin/consumos`, protegidos por rol `ADMIN`:

- `GET /api/admin/consumos?ambito=FLOR|RAMO|ADICION|BASE_PERSONALIZADO&referenciaId=...`
- `PUT /api/admin/consumos` o `PUT /api/admin/consumos/{ambito}/{referenciaId}` para reemplazar las reglas activas de un ámbito de forma transaccional.

Reglas:

- Un `PUT` reemplaza la lista completa de recetas de ese ámbito.
- Validar que el insumo exista, esté activo y que la cantidad sea mayor que cero.
- Rechazar filas con ámbitos incompletos o contradictorios.
- La respuesta devuelve las reglas guardadas con el insumo y su unidad.

### 8.4 Endpoints existentes a ajustar

- `FlorService.obtenerAdicionesDisponibles()`:
  - poblar `unidadMedida`, `stockVendible` y `disponibleEfectivo`;
  - para adiciones con receta, calcular disponibilidad efectiva según los insumos;
  - para adiciones sin receta, usar su propio stock;
  - no asumir que todos los ítems con estado `DISPONIBLE` tienen stock.
- `InventarioDTO` y `InventarioService`:
  - incluir unidad, stock reservado y vendible;
  - asegurar que el alta desde admin asigne `DISPONIBLE`.
- `RamoService`:
  - si se decide validar receta en catálogo, ajustar `stockVendible`/`disponibleEfectivo` de ramos.
- `WompiController`:
  - devolver los nuevos detalles de insumos en 409;
  - liberar insumos en `liberarSiFueCreado()`.

## 9. Administración

### 9.1 Inventario

Archivos principales:

- `frontend-flp/app/models/inventario.model.ts`
- `frontend-flp/app/stores/inventario.store.ts`
- `frontend-flp/app/services/inventario.service.ts`
- `frontend-flp/app/components/inventario/InventarioSection.vue`
- `frontend-flp/app/pages/admin/inventario.vue`

Cambios:

- Selector de `unidadMedida`.
- Entrada de stock con decimales cuando la unidad lo permita; solo enteros para `UNIDAD`, `PAR`, `HOJA`.
- Mostrar stock total, reservado y vendible.
- Validar en UI y backend que el stock total no quede por debajo del reservado activo.
- Mostrar la unidad junto a las cantidades (`1.5 m`, `20 g`, `3 unidades`).
- Para cada adición, sección “Receta de esta adición” que permita agregar insumos y cantidades.
- Si la adición no tiene receta, mostrar aviso de que se consumirá su propio stock 1:1.
- Impedir cambiar la unidad de un insumo con recetas o reservas activas y explicar el motivo.

### 9.2 Tipos de flor

Archivos principales:

- `frontend-flp/app/components/negocio/OpcionesSection.vue`
- `frontend-flp/app/stores/negocio.store.ts`

Cambios:

- En la edición/configuración de cada `TipoFlor`, agregar sección “Consumo de insumos por unidad”.
- Permitir agregar, editar y eliminar filas de insumo + cantidad.
- Mostrar la unidad del insumo seleccionado.
- Guardar mediante el API de recetas con ámbito `FLOR`.

### 9.3 Ramos de catálogo

Archivos principales:

- `frontend-flp/app/components/negocio/CatalogoSection.vue`
- `frontend-flp/app/stores/negocio.store.ts`
- `frontend-flp/app/components/negocio/ProductDetailModal.vue` (si aplica a la vista de detalle)

Cambios:

- En el formulario de ramo, agregar sección “Insumos fijos del ramo”.
- Mostrar una vista previa del consumo estimado combinando:
  - receta fija del ramo;
  - receta por unidad de las flores de `DetalleRamo`.
- Guardar las reglas con ámbito `RAMO`.
- Aclarar que esta receta es adicional al stock de ramos terminados.

### 9.4 Base de ramo personalizado

Archivo sugerido:

- `frontend-flp/app/components/negocio/OpcionesSection.vue` o una nueva sección de configuración en el área de negocio.

Cambios:

- Sección “Insumos base por ramo personalizado”.
- Lista de insumos + cantidades que se consumen una vez por cada ramo personalizado.
- Guardar mediante el API de recetas con ámbito `BASE_PERSONALIZADO`.

### 9.5 Pedidos

Archivos:

- `frontend-flp/app/pages/admin/pedidos.vue`
- `frontend-flp/app/pages/admin/pedidos/[id].vue`

Cambios:

- Mostrar en `notaRevision` los insumos faltantes cuando el pago tardío no pudo consumir reservas.
- Mantener el banner global y el badge por pedido de Fase 1.

## 10. Flujo cliente

### 10.1 Carrito de catálogo

Archivos:

- `frontend-flp/app/stores/cart.store.ts`
- `frontend-flp/app/components/catalogo/CarritoLateral.vue`
- `frontend-flp/app/components/catalogo/ContCartInterno.vue`

Cambios:

- Ampliar `stockConflictos` o agregar `conflictosInsumos` con estructura que identifique recurso, ID, nombre, solicitado, disponible y unidad.
- Antes de iniciar pago, enviar el carrito completo al endpoint de revalidación.
- Mostrar conflictos de insumos con su unidad, por ejemplo:
  - “Cinta satén: solicitado 2.5 m, disponible 1.25 m”.
- Bloquear el pago mientras existan conflictos.
- Al recibir 409 de `/iniciar-rapido`, mapear también los detalles de insumo y mantener al cliente en el carrito.
- Actualizar cantidades y limpiar conflictos cuando el cliente ajuste el carrito.

### 10.2 Ramo personalizado

Archivos:

- `frontend-flp/app/stores/ramoPersonalizado.ts`
- `frontend-flp/app/pages/flor/adiciones.vue`
- `frontend-flp/app/pages/flor/resumen-pedido.vue`
- `frontend-flp/app/components/catalogo/ContCartInterno.vue` (personalizados del carrito)

Cambios:

- Mostrar unidad y stock disponible en las adiciones.
- Deshabilitar adiciones sin stock efectivo.
- Limitar la cantidad máxima según stock cuando aplique.
- En `resumen-pedido.vue`, validar stock antes de iniciar Wompi y manejar 409 con conflictos de insumos.
- Si el endpoint de adiciones devuelve disponibilidad efectiva de recetas, reflejarla en la UI.

### 10.3 Detalle de producto y catálogo

- Si se implementa disponibilidad efectiva por receta en catálogo, deshabilitar la compra de ramos agotados por insumos.
- Si queda para una fase posterior, mantener la advertencia y el rechazo en backend.

## 11. Pruebas

### 11.1 Backend — cálculo de consumo

Tests unitarios/servicio para `ConsumoEstandarService`:

- Consumo por tipo de flor con cantidades enteras y decimales.
- Consumo fijo por ramo de catálogo.
- Combinación de receta fija + flores de `DetalleRamo`.
- Consumo base de ramo personalizado.
- Adición con receta y adición sin receta (1:1).
- Varias flores y adiciones en un mismo pedido.
- Agregación de un mismo insumo proveniente de varias fuentes.
- Stock ilimitado (`null`).
- Ausencia de reglas: no consume insumos.
- Validación de cantidades inválidas y ámbitos incompletos.

### 11.2 Backend — reservas e integración

Tests de integración similares a `ReservaStockIntegrationTest`:

- Reserva exitosa de insumos al crear pedido.
- Conflicto por insumo con 409 y detalle correcto.
- Atomicidad: si falla un insumo, no queda reserva de ramo ni pedido parcial.
- Consumo definitivo al confirmar pago completo.
- Liberación al rechazar pago, cancelar o fallar la iniciación.
- Expiración por TTL.
- Renovación en pago parcial.
- Pago tardío sin insumo: `requiereRevision` y nota.
- Idempotencia de webhook y de reservas por pedido/insumo.
- Concurrencia: dos pedidos compitiendo por el último insumo no generan stock negativo.
- Validación admin: no permitir stock inferior al reservado ni cambio de unidad con recetas/reservas activas.
- Adición con receta: se consume la receta y no el stock propio.

### 11.3 Backend — controladores

- `WompiControllerTest`: 409 con detalles de ramos e insumos; estructura JSON compatible.
- Tests de `POST /api/catalogo/validar-stock`.
- Tests de API admin de recetas: permisos, reemplazo de reglas y validaciones.

### 11.4 Frontend

- `pnpm build` sin errores.
- Pruebas manuales:
  - crear insumo con unidad métrica y stock decimal;
  - configurar receta por flor, ramo, base personalizada y adición;
  - comprar ramo de catálogo y verificar descuento de insumos;
  - pedir ramo personalizado con flores y adiciones;
  - verificar que una adición con receta no descuente su propio stock;
  - verificar que una adición sin receta descuente su stock;
  - forzar conflicto de insumo y ver mensaje con unidad;
  - verificar reservas y liberaciones en admin/pedidos.

### 11.5 Comandos de verificación

```bash
# Backend
cd backend-flp
mvn test

# Frontend
cd frontend-flp
pnpm build
```

Nota: en el entorno actual, Maven local (`mvn`) funciona; `mvnw` puede fallar por problemas de red. Mantener la suite existente en verde (110 tests al cierre de Fase 1).

## 12. Orden de implementación sugerido

1. **Migración SQL y modelo de inventario**:
   - script SQL;
   - `UnidadMedida`;
   - `Inventario.stock` decimal;
   - DTOs y validaciones;
   - corrección de `estado` por defecto.
2. **Recetas de consumo**:
   - entidad `ConsumoEstandar`, repositorio;
   - `ConsumoEstandarService` y cálculo de requerimientos;
   - API administrativa.
3. **Reservas de insumos**:
   - entidad `ReservaInsumo`, repositorio;
   - `ReservaInsumoService`;
   - integración atómica en creación de pedido;
   - consumo/liberación/renovación/expiración;
   - integración con Wompi.
4. **Conflictos y validación pública**:
   - ampliar `StockInsuficienteException`;
   - endpoint de revalidación;
   - ajustes en controladores.
5. **UI administrativa**:
   - inventario con unidades y stock reservado/vendible;
   - recetas por flor, ramo, base personalizada y adición.
6. **UI cliente**:
   - adiciones con disponibilidad/unidad;
   - carrito y personalizado con revalidación;
   - manejo de 409.
7. **Pruebas y ajustes**:
   - suite backend;
   - build frontend;
   - pruebas manuales de Punta a Punta.

## 13. Riesgos y mitigaciones

| Riesgo | Mitigación |
|---|---|
| Deadlocks al reservar ramos e insumos | Bloquear siempre en el mismo orden: pedido, ramos por ID ascendente, insumos por ID ascendente. |
| Reservas parciales si falla un insumo | Todo el proceso de cálculo, reserva y creación del pedido en una única transacción. |
| Cambio de unidad reinterpreta recetas existentes | Bloquear cambio de unidad con recetas o reservas activas. |
| Stock decimal con errores de precisión | Usar `BigDecimal` en backend, escala 3 y validaciones de redondeo; no usar `double` para cálculos. |
| Hibernate no migra `integer` a `numeric` | Script SQL explícito y respaldo previo. |
| Adiciones con receta y stock propio generan doble descuento | Regla explícita: si hay receta activa, no se descuenta el stock propio de la adición. |
| Pago tardío deja stock negativo | No consumir parcialmente; marcar `requiereRevision` con nota de insumos faltantes. |
| Recetas mal configuradas bloquean ventas | Validación y vista previa del consumo estimado en admin; permitir desactivar reglas. |
| Rendimiento del cálculo de recetas | Consultar reglas activas por lotes y agrupar requerimientos antes de bloquear inventarios. |

## 14. Fuera de alcance

- Módulo de producción/fabricación que descuente insumos al crear stock de ramos.
- Órdenes de compra a proveedores.
- Costeo automático de pedidos a partir del costo de insumos.
- Conversión automática entre unidades (por ejemplo, receta en `cm` para insumo configurado en `m`).
- Reembolsos automáticos para pagos tardíos sin stock; solo se marca revisión.
- Limpieza o migración del campo `fotoRamo` (`@Lob` base64), que sigue fuera del alcance.

## 15. Archivos principales afectados

### Backend

- `model/Inventario.java`
- `model/enums/UnidadMedida.java` (nuevo)
- `model/ConsumoEstandar.java` (nuevo)
- `model/ReservaInsumo.java` (nuevo)
- `model/enums/EstadoReserva.java` (reutilizado)
- `repository/ConsumoEstandarRepository.java` (nuevo)
- `repository/ReservaInsumoRepository.java` (nuevo)
- `repository/InventarioRepository.java`
- `services/ConsumoEstandarService.java` (nuevo)
- `services/ReservaInsumoService.java` (nuevo)
- `services/ReservaStockService.java`
- `services/ReservaStockExpirationJob.java`
- `services/InventarioService.java`
- `services/FlorService.java`
- `services/PedidoService.java`
- `services/WompiService.java`
- `services/RamoService.java`
- `controller/WompiController.java`
- `controller/InventarioController.java`
- `controller/AdminInventarioController.java`
- `controller/ConsumoEstandarController.java` (nuevo)
- `controller/CatalogoValidacionController.java` o controlador equivalente (nuevo)
- `exception/StockInsuficienteException.java`
- `exception/GlobalExceptionHandler.java`
- `dto/InventarioDTO.java`
- `dto/StockConflictoDTO.java` o ampliación del DTO existente
- `config/SecurityConfig.java`
- `config/DataInitializer.java` (solo si se agregan datos de ejemplo; no obligatorio)
- `docs/sql/fase2-inventario-unidades.sql` (nuevo)

### Frontend

- `app/models/inventario.model.ts`
- `app/stores/inventario.store.ts`
- `app/services/inventario.service.ts`
- `app/components/inventario/InventarioSection.vue`
- `app/pages/admin/inventario.vue`
- `app/components/negocio/OpcionesSection.vue`
- `app/components/negocio/CatalogoSection.vue`
- `app/components/negocio/ProductDetailModal.vue` (si aplica)
- `app/stores/negocio.store.ts`
- `app/stores/cart.store.ts`
- `app/stores/ramoPersonalizado.ts`
- `app/components/catalogo/CarritoLateral.vue`
- `app/components/catalogo/ContCartInterno.vue`
- `app/pages/flor/adiciones.vue`
- `app/pages/flor/resumen-pedido.vue`
- `app/pages/admin/pedidos.vue`
- `app/pages/admin/pedidos/[id].vue`
- `app/models/pedido.model.ts`

## 16. Criterios de aceptación

- [ ] Se puede configurar la unidad de medida y stock decimal de un insumo desde el admin.
- [ ] Un ítem creado desde el admin queda `DISPONIBLE` y aparece en adiciones.
- [ ] Se pueden configurar recetas por tipo de flor, ramo de catálogo, base personalizada y adición.
- [ ] Al crear un pedido se reservan ramos e insumos de forma atómica.
- [ ] Si falta un insumo, el pedido se rechaza con 409 y detalle legible.
- [ ] Al confirmar pago completo se descuentan ramos e insumos.
- [ ] Al rechazar/cancelar/expirar un pago se liberan las reservas de ambos tipos.
- [ ] Una adición con receta consume la receta; una sin receta consume su propio stock.
- [ ] El stock nunca queda negativo ni se sobrevende un insumo.
- [ ] El admin no puede dejar stock por debajo de lo reservado ni cambiar unidad con reglas activas.
- [ ] El cliente ve conflictos de insumos con unidad antes o durante el pago.
- [ ] La suite backend y el build frontend pasan sin regresiones.
- [ ] No se ejecuta `git commit` ni `git push` sin autorización explícita.
