# Plan económico, despliegue y SEO — Flores Eternas LP

> Documento interno de trabajo para retomar la ejecución sin perder contexto.
> Fecha de elaboración: 2026-12-28. Precios estimados en USD con corte a diciembre de 2026; verificar tarifas, impuestos y disponibilidad antes de contratar. No hacer `git commit` ni `git push` sin solicitud expresa.

## 1. Contexto y decisiones tomadas

- Proyecto: Flores Eternas LP (`frontend-flp` en Nuxt 4 + Vue 3 + Pinia; `backend-flp` en Spring Boot 4 + PostgreSQL).
- Estado funcional: el sitio, el carrito, el flujo de ramos personalizados, Wompi, el panel administrativo, pedidos y correo ya están implementados.
- Base remota de referencia: `origin/testing` (último cambio funcional: `f2e0b09`, firma del webhook de Wompi). La rama local `Desarrollo-Monte` está desactualizada y tiene cambios locales sin commit que se deben preservar al integrar.
- **Decisiones ya tomadas:**
  - Dominio: `.com`, con cuenta de Wompi de persona natural.
  - IA (Gemini): **desactivada temporalmente en el lanzamiento**; ocultar la UI de generación y bloquear `/api/gemini/**`. Costo de IA en lanzamiento: USD 0.
  - Frontend: pendiente de confirmar entre Cloudflare (recomendado) y mantener Vercel Hobby.
  - Backend y base de datos: pendiente de confirmar entre las tres opciones de la sección 3.
- Documentos relacionados:
  - [`plan-correccion-stock.md`](./plan-correccion-stock.md): diagnóstico y plan técnico de inventario/stock. No duplicar aquí su detalle.
  - [`propuesta-opciones-clienta.docx`](./propuesta-opciones-clienta.docx): versión en lenguaje sencillo para la clienta.

## 2. Opciones de alojamiento para el frontend

El frontend no tiene `server/api`, no contiene secretos y carga los datos del catálogo en el cliente con `onMounted`. Por eso se puede publicar como SPA estática sin reescribir la aplicación.

| Opción | Costo estimado | Límites y características | Esfuerzo de migración | Cuándo usarla |
|---|---:|---|---|---|
| **Cloudflare Workers Static Assets** (o Pages) | **USD 0/mes** | Solicitudes a archivos estáticos gratis e ilimitadas; en Workers, las invocaciones de script tienen 100 000 req/día en plan gratuito; TLS, CDN global, mitigación DDoS y reglas de rate limiting del plan gratuito; uso comercial permitido en el plan gratuito. | Bajo-medio: build estático, `NUXT_PUBLIC_API_BASE` de build, fallback SPA para rutas dinámicas y pruebas. | **Recomendada** para lanzar y para absorber picos de tráfico sin costo de banda ancha. |
| **Vercel Hobby** | **USD 0/mes** | 100 GB de transferencia y 1 000 000 de solicitudes CDN al mes; 100 despliegues/día; si se excede el límite, Hobby puede pausar la función o el proyecto hasta el siguiente ciclo. La guía vigente de Fair Use (actualizada el 2026-12-15) incluye ecommerce y marketing sites como ejemplos de uso razonable; verificar términos si el volumen crece. | Casi nulo: el proyecto ya está desplegado allí. | Mantenerlo si se quiere lanzar sin migrar. El sitio actual funciona y es suficiente para una florería pequeña. |
| **Railway (frontend actual con Node/Nuxt)** | ~USD 2–5/mes según consumo | Corre como servicio Node; añade costo de cómputo y otro servicio que mantener. | Bajo. | Solo si se necesita SSR y se quiere una única plataforma. No es necesario para este proyecto. |
| **Netlify Free** | USD 0 con 300 créditos/mes | Modelo por créditos: 15 créditos por deploy de producción y 20 créditos por GB de banda ancha (referencia dic-2026); menos holgado para despliegues frecuentes. | Bajo. | No recomendada como opción principal. |
| **VPS genérico** | Desde ~USD 5/mes | Mucho más barato en papel, pero toda la configuración de sistema operativo, parches, TLS, firewall, backups y monitoreo queda a cargo nuestro. | Alto. | No recomendada para una sola persona ni para seguridad primero. |

**Recomendación:** migrar el frontend a **Cloudflare** (Workers Static Assets o Pages) manteniendo Vercel Hobby como respaldo hasta validar el dominio nuevo. La razón no es solo el precio: las solicitudes a estáticos son libres y el plan gratuito de Cloudflare ofrece más margen ante picos de tráfico que el límite de 100 GB de Vercel. Si se decide no migrar, **Vercel Hobby es una opción válida y gratuita para el lanzamiento**.

**Consideración SEO al migrar:** el catálogo ya se carga con JavaScript en el cliente y hoy los productos se muestran en un modal sin URL propia. Pasar a estático no empeora el SEO actual. Para SEO de producto será necesario crear rutas como `/ramo/[slug]` y prerenderizarlas o usar SSR híbrido; evaluarlo como fase posterior, no como requisito de lanzamiento.

## 3. Opciones de backend y base de datos

El backend Spring Boot debe estar siempre activo para atender el catálogo, el carrito, el webhook de Wompi y el panel administrativo. **Neon es únicamente una base de datos PostgreSQL: no reemplaza el backend ni su alojamiento.**

| Opción | Costo mensual estimado | Cómo se compone | Backups y seguridad | Pros / contras | Recomendación |
|---|---:|---|---|---|---|
| **A. Railway Pro + PostgreSQL en el mismo proyecto** | **~USD 20–25/mes** | Railway Pro: USD 20/mes mínimo con USD 20 de crédito de uso incluido; backend + PostgreSQL normalmente caben cerca de ese valor. | Red privada dentro del proyecto; backups y PITR gestionados asociados al plan Pro según la documentación de Railway; confirmar que queden activados al crear la base y probar una restauración. | Una sola plataforma y factura; menos accesos públicos; mejor operación y tranquilidad. Es la opción más segura y simple de administrar. | **Recomendada si ya se recibirán pedidos y pagos reales.** |
| **B. Railway Hobby + Neon (Launch pago por uso)** | **~USD 10–15/mes** | Backend en Railway Hobby (mínimo USD 5/mes con USD 5 de crédito) + PostgreSQL en Neon (capa gratuita o Launch pago por uso, normalmente pocos dólares al mes). | Neon gestiona la base con historial de restauración de 7 días en Launch (confirmar límites vigentes); conexión TLS desde Railway. | Más económico; dos proveedores y dos paneles; Neon puede suspender cómputo por inactividad en la capa gratuita; la base queda fuera de la red privada de Railway. | **Buena opción económica** si el presupuesto manda; usar Neon Launch para producción, no solo Free. |
| **C. Railway Hobby + backups externos programados** | **~USD 8–15/mes** | Backend y PostgreSQL en Railway Hobby; respaldo lógico con `pg_dump` programado hacia Cloudflare R2 u otro destino. | Copias gestionadas por nosotros; hay que programar el cron, monitorear fallos, cifrar y probar restauraciones periódicamente. | El más barato en Railway, pero el respaldo depende de nuestro proceso manual. Si falla el cron o nadie prueba la restauración, no hay garantía real. | Solo si se acepta el trabajo operativo extra y se documenta el procedimiento de restauración. |

**Recomendación:** **opción A (Railway Pro + Postgres)** si el presupuesto lo permite, porque prioriza seguridad y reduce el trabajo manual. Si el presupuesto máximo es estricto, usar **opción B (Railway Hobby + Neon Launch)** y activar el historial de restauración. La opción C solo debe elegirse si se va a mantener y probar el respaldo externo de forma disciplinada.

**Notas para la implementación:**
- El healthcheck de Railway apunta a `/actuator/health`, pero Spring Security no lo permite hoy; hay que verificar y corregir el healthcheck o permitir solo ese endpoint.
- Configurar alertas de presupuesto en Railway.
- No exponer PostgreSQL públicamente si está en Railway; en Neon, restringir accesos y usar TLS.
- Probar una restauración real antes de abrir ventas.

## 4. Costos complementarios

| Concepto | Costo estimado | Notas |
|---|---:|---|
| Dominio `.com` en Cloudflare Registrar | **~USD 11,17/año** (≈ USD 0,93/mes) | Renovación a precio de registro; precios sin impuestos. `.com.co` está alrededor de USD 15/año y `.co` alrededor de USD 30/año, pero ya se eligió `.com`. Verificar disponibilidad del nombre. |
| DNS, TLS, CDN, DDoS y WAF básico en Cloudflare | **USD 0/mes** | Plan gratuito de Cloudflare. |
| Correo transaccional en Brevo | **USD 0/mes** hasta 300 correos/día | Verificar dominio con SPF, DKIM y DMARC. Planes pagos desde ~USD 9/mes si se supera el límite. Sustituir Gmail en producción. |
| Cloudflare R2 para imágenes | **USD 0/mes** hasta 10 GB, con 1 millón de operaciones Clase A y 10 millones Clase B; sin costo de salida | Fase 2: hoy las imágenes del catálogo se guardan como base64 en PostgreSQL. Migrar a R2 reduce peso y costo de la base de datos. Tarifas de exceso: consultar la página vigente. |
| Comisión de Wompi | **~2,65% + COP 700 + IVA** por transacción exitosa (Plan Avanzado, referencial) | Confirmar el plan tarifario al activar la cuenta. No es un costo fijo mensual: solo aplica a ventas exitosas. Onboarding de persona natural: cédula, RUT y cuenta bancaria; el primer desembolso puede tardar hasta 30 días según condiciones vigentes. |
| IA generativa (Gemini) | **USD 0/mes** en lanzamiento porque estará desactivada | Si se activa después: facturación por imagen según modelo/resolución (referencia: ~USD 0,03–0,11/imagen en modelos actuales de generación de imágenes) y debe implementarse límite de gasto mensual, rate limiting y protección anti-bots. |
| Herramientas SEO | **USD 0/mes** | Google Search Console, Bing Webmaster Tools y Google Business Profile son gratuitas. No incluir publicidad paga en el lanzamiento sin medir primero. |
| Impuestos y TRM | Variable | Los servicios se cobran en USD; pueden aplicar IVA/impuestos locales y variación de la tasa de cambio. |

### Escenarios de costo total recurrente

| Escenario | Frontend | Backend + BD | Dominio prorrateado | Correo / R2 / IA | Total aproximado/mes |
|---|---|---|---|---:|---:|
| **Recomendado** | Cloudflare USD 0 | Railway Pro + Postgres USD 20–25 | ~USD 0,93 | USD 0 | **~USD 21–26 + comisiones Wompi** |
| **Económico** | Cloudflare USD 0 | Railway Hobby + Neon Launch USD 10–15 | ~USD 0,93 | USD 0 | **~USD 11–16 + comisiones Wompi** |
| **Básico con respaldo manual** | Cloudflare USD 0 | Railway Hobby + backups externos USD 8–15 | ~USD 0,93 | USD 0 | **~USD 9–16 + comisiones Wompi** |
| **Mantener Vercel Hobby** | Vercel Hobby USD 0 | Según opción elegida (A/B/C) | ~USD 0,93 | USD 0 | Igual al backend elegido; sin migración inicial, pero con límites de Vercel |

No incluye: compra de imágenes/fotos, diseño adicional, publicidad, dominio de correo o servicios extra no listados.

## 5. SEO y posicionamiento

### 5.1 Punto de partida

- El catálogo se obtiene al montar la página (`CatalogoPublico.vue` llama al API en `onMounted`), no viene incrustado en el HTML inicial.
- Los productos se abren en un modal (`ProductDetailModal.vue`); hoy no existen URLs individuales por ramo.
- El panel administrador vive en `/admin/*`; las páginas privadas no deben indexarse.
- No hay evidencia de Google Search Console, sitemap, datos estructurados ni Google Business Profile configurados.
- La cuenta de Instagram `@floreseternaslp_palmira` ya está enlazada desde la página principal.

### 5.2 Qué significa el cambio a estático para SEO

- Las páginas de contenido (portada, “Conócenos”, textos de marca) pueden prerenderizarse y entregarse como HTML completo desde la CDN, lo que favorece velocidad y rastreo.
- El catálogo y la disponibilidad seguirán cargándose dinámicamente desde el backend; eso no cambia por usar Cloudflare o Vercel.
- El cambio a estático no empeora el SEO actual y puede mejorar la velocidad. El trabajo de SEO real está en contenido, dominio propio, ficha local, metadatos y reseñas.

### 5.3 Plan SEO inicial (sin costo adicional)

1. **Dominio y configuración base**
   - Publicar con dominio propio `.com` (no usar `vercel.app` ni `railway.app` como URL principal).
   - Definir una sola URL canónica (`https://www.dominio.com` o `https://dominio.com`) y redirigir la otra.
   - Asegurar HTTPS en todo el sitio y en la API.
   - Configurar `lang="es-CO"` y una etiqueta `<h1>` clara por página.

2. **Indexación y rastreo**
   - Crear `robots.txt` que permita la tienda y bloquee `/admin` y las páginas de pago privadas.
   - Añadir `noindex` en login, recuperación de contraseña, checkout y panel admin.
   - Generar `sitemap.xml` con la portada y las páginas públicas relevantes.
   - Dar de alta el dominio en Google Search Console y Bing Webmaster Tools; enviar el sitemap.

3. **Metadatos y redes sociales**
   - Títulos y descripciones únicos para portada y secciones públicas, orientados a búsquedas locales como “flores eternas Palmira”, “ramos eternos Palmira” y “arreglos florales eternos Palmira”.
   - Open Graph y Twitter Card con imagen atractiva para compartir por WhatsApp e Instagram.
   - Textos sugeridos para la portada: propuesta de valor, zona de entrega, cómo comprar, garantías y contacto.
   - Revisar textos alternativos (`alt`) de las imágenes del catálogo.

4. **SEO local (prioritario para la florería)**
   - Crear o reclamar **Google Business Profile** en Palmira, Valle del Cauca: categoría, descripción, horarios, teléfono, dirección o zona de servicio, fotos reales y enlace a la web.
   - Mantener nombre, dirección y teléfono (NAP) consistentes en web, Google, Instagram y Wompi.
   - Pedir reseñas a clientes satisfechos y responderlas.
   - Enlazar la web desde Instagram y agregar enlaces a WhatsApp/Instagram según se decida.

5. **Datos estructurados**
   - Implementar `LocalBusiness` en JSON-LD en la portada (nombre, dirección, teléfono, redes, horario).
   - Si en una fase posterior se crean páginas por producto, añadir `Product` y `BreadcrumbList`; no marcarlas como productos si no existen URLs propias.

6. **Rendimiento**
   - Optimizar imágenes a WebP/AVIF y tamaños adecuados; las imágenes base64 dentro de PostgreSQL son pesadas, por lo que conviene migrarlas a Cloudflare R2 en fase 2.
   - Aprovechar CDN de Cloudflare y caché de assets estáticos; evitar JavaScript innecesario.
   - Medir Core Web Vitals en móvil; el comercio local recibe mucho tráfico móvil.

7. **Contenido y evolución**
   - Publicar contenido útil: cuidados de flores eternas, ideas para regalar, fechas especiales, guías de tamaño, preguntas frecuentes.
   - Evaluar SEO por producto en una fase posterior: crear rutas `/ramo/[slug]` con slugs estables y prerenderizado/SSR híbrido; en Cloudflare el SSR cuenta como invocación de Worker script (límite gratuito de 100 000 req/día). No es necesario para el lanzamiento.
   - El SEO es gradual y no garantiza posiciones: medir con Search Console y ajustar.

### 5.4 Qué no prometer a la clienta

- No garantizar primeros lugares de Google ni ventas inmediatas por SEO.
- No vender publicidad paga en el lanzamiento sin presupuesto y seguimiento.
- No decir que la web “se actualiza sola en Google” de inmediato: el rastreo y la indexación toman tiempo.

## 6. Dependencias antes de abrir ventas

Aunque no son parte del costeo mensual, estas correcciones deben completarse antes de producción (detalle en `plan-correccion-stock.md` y en el análisis técnico previo):

- [ ] Corregir idempotencia y validación del webhook de Wompi (hoy suma `montoPagado` de nuevo si el evento se repite).
- [ ] Validar el pago en la página de resultado contra el backend; no confiar en parámetros de URL.
- [ ] Corregir validación/reserva de stock (ver `plan-correccion-stock.md`).
- [ ] Restringir CORS a los dominios exactos de producción (hoy usa patrones amplios de Vercel/Railway).
- [ ] Eliminar o rotar la contraseña de administrador por defecto; revisar expiración e invalidación de sesiones.
- [ ] Desactivar IA en lanzamiento y bloquear `/api/gemini/**`.
- [ ] Añadir rate limiting a login, creación de pedidos y endpoints públicos; usar Cloudflare/backend.
- [ ] Corregir healthcheck `/actuator/health` de Railway.
- [ ] Retirar `backend-flp/logs/admin-login.log` del seguimiento de Git; contiene correos/IPs.
- [ ] Configurar backups y probar restauración.
- [ ] Migrar a Flyway/Liquibase y `ddl-auto=validate` en producción.
- [ ] Sustituir SMTP Gmail por Brevo/Resend con dominio verificado.
- [ ] Añadir pruebas de Wompi, stock, CORS y seguridad.

## 7. Decisiones pendientes

| Decisión | Opciones | Estado | Recomendación |
|---|---|---|---|
| Frontend | Cloudflare vs mantener Vercel Hobby | Pendiente | Cloudflare si se acepta migración pequeña; Vercel Hobby es válido para lanzar. |
| Backend y BD | A: Railway Pro + Postgres; B: Railway Hobby + Neon; C: Railway Hobby + backups externos | Pendiente | A por seguridad y menores tareas manuales; B si el presupuesto es estricto. |
| Nombre de dominio `.com` | Pendiente de definir y verificar disponibilidad | Pendiente | Nombre corto, fácil de recordar y asociado a la marca. |
| Cuenta Wompi persona natural | Pendiente de verificar si ya está en trámite | Pendiente | Abrirla cuanto antes; validación y desembolsos pueden tardar. |
| SEO por producto | Requiere rutas propias `/ramo/[slug]` | Fase posterior | No bloquear el lanzamiento por esto. |
| IA generativa | Desactivada al lanzamiento | Decidida: desactivada | Reevaluar cuando existan rate limiting, presupuesto y control de costos. |

## 8. Checklist de ejecución cuando se apruebe cada opción

1. **Base de trabajo Git**
   - [ ] Guardar los cambios locales de `application.properties`.
   - [ ] Crear rama de trabajo desde `origin/testing` y llevar solo los cambios locales útiles.
   - [ ] Sacar `backend-flp/logs/admin-login.log` del seguimiento.
   - [ ] Confirmar que no se hará commit/push sin orden expresa.

2. **Correcciones funcionales y de seguridad**
   - [ ] Aplicar el plan de `plan-correccion-stock.md`.
   - [ ] Corregir webhook Wompi, página de resultado, admin por defecto, CORS, healthcheck y rate limiting.
   - [ ] Desactivar IA en UI y backend.
   - [ ] Agregar pruebas y ejecutarlas (`mvn test`, `pnpm build`).

3. **Infraestructura**
   - [ ] Registrar dominio `.com` en Cloudflare y configurar DNS/TLS/WAF/rate limiting.
   - [ ] Aprovisionar backend y PostgreSQL según opción A/B/C; activar backups.
   - [ ] Configurar variables de entorno de producción (BD, JWT, Wompi, correo, URL frontend/API).
   - [ ] Desplegar backend y comprobar salud real.
   - [ ] Adaptar Nuxt a SPA estática, configurar fallback y publicar en Cloudflare; mantener Vercel Hobby como respaldo.
   - [ ] Configurar CORS exacto y `Cache-Control: no-store` en catálogo/disponibilidad; bypass de caché para `/api/*`.
   - [ ] Probar restauración de backup.

4. **Pagos y correo**
   - [ ] Completar onboarding Wompi persona natural.
   - [ ] Configurar webhook productivo `https://api.<dominio>/api/pagos/wompi/webhook`.
   - [ ] Probar en sandbox: pago completo, pago parcial, rechazo, duplicado, carrito con ramo agotado.
   - [ ] Configurar Brevo con dominio verificado (SPF/DKIM/DMARC) y probar correos de pedido y recuperación.

5. **SEO inicial**
   - [ ] Verificar dominio en Search Console y Bing.
   - [ ] Publicar `robots.txt`, `sitemap.xml`, metadatos, Open Graph y `noindex` en admin.
   - [ ] Configurar Google Business Profile.
   - [ ] Añadir `LocalBusiness` en JSON-LD.
   - [ ] Medir velocidad móvil y corregir imágenes pesadas.

6. **Cierre**
   - [ ] Revisar que no queden credenciales por defecto ni datos de prueba.
   - [ ] Monitoreo de uptime y errores; alertas de presupuesto.
   - [ ] Lanzamiento controlado y revisión de pedidos/pagos durante los primeros días.
   - [ ] Documentar runbook básico: cómo reiniciar, restaurar backup, rotar secretos y contactar soporte.

## 9. Cómo usar este documento

- Antes de contratar cualquier servicio, verificar precios y límites vigentes; las tarifas cloud cambian con frecuencia.
- Mantener sincronizadas las cifras con `propuesta-opciones-clienta.docx`; si cambia una opción, actualizar ambos.
- Registrar aquí las decisiones finales (frontend, backend, dominio, fechas) para no depender de memoria.
