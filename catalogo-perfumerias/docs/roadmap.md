# Roadmap

Estado: ⬜ pendiente · 🟡 en curso · ✅ terminado
Etapa actual: **14**

## Fase de diseño (en el chat, sin código)

### ✅ Etapa 1 — Análisis y MVP
Resumen, MVP vs segunda versión, riesgos, decisiones pendientes.
Resultado: preguntas abiertas de spec.md resueltas y MVP definido abajo.

### ✅ Etapa 2 — Arquitectura y decisiones
Arquitectura general, estructura de carpetas, decisión de frontend por SEO (D-001), JWT vs sesión, servicio de imágenes.
Resultado: entradas en decisiones.md.

### ✅ Etapa 3 — Modelo de datos
Entidades, atributos, relaciones, cardinalidades, PK, FK, restricciones, esquema relacional y SQL inicial.
Resultado: docs/modelo-datos.md.

## Fase de construcción (Claude Code, en el repo)
Cada etapa se divide en tareas chicas. Cada tarea = una rama o un commit. Los tests se escriben junto con el código, no al final.

### ✅ Cambio de alcance — Carrito, pedidos y pagos (antes de la Etapa 4)
Primer cliente real: carrito y pago online con Mercado Pago Checkout Pro, y migración desde su sitio actual.
Resultado: módulo en spec.md, tablas y flujo en modelo-datos.md, D-016 a D-018 (D-006 reemplazada, D-009 y D-012 actualizadas), reglas de pagos en CLAUDE.md.

### ✅ Etapa 4 — Base del backend
Proyecto Spring Boot, configuración MySQL con variables de entorno, Flyway, entidades y repositorios.
La V1 ya usa `productos.stock` (cantidad, D-017). Las tablas de pedidos y pagos se crean en la Etapa 12.
- ✅ 4.1 Proyecto Spring Boot (Java 25, Spring Boot 4.1, configuración por variables de entorno)
- ✅ 4.2 MySQL local: base, usuario y conexión
- ✅ 4.3 Migración V1 con el esquema inicial
- ✅ 4.4 Datos de demo (perfil dev, D-020)
- ✅ 4.5 Entidades JPA y enums
- ✅ 4.6 Repositorios y test de filtrado por perfumería

### ✅ Etapa 5 — Lógica de negocio
Services + tests, DTOs, mappers, validaciones.
Los services reciben el `perfumeriaId` como parámetro (D-021); DTOs como records y mappers a mano (D-022).
Fuera de esta etapa: listado público con filtros (Etapa 9), imágenes (Etapa 11), "producto con pedidos → 409" (Etapa 12), `@RestControllerAdvice` (Etapa 6).
- ✅ 5.1 Excepciones propias (404 y 409) y decisiones D-021 y D-022
- ✅ 5.2 Marcas: DTOs, mapper, service y tests
- ✅ 5.3 Tipos de producto: DTOs, mapper, service y tests
- ✅ 5.4 Generador de slugs (D-014) y tests
- ✅ 5.5 Categorías: DTOs, mapper, service y tests
- ✅ 5.6 Productos: crear, editar y eliminar, con validación de relaciones (D-013)
- ✅ 5.7 Productos: cambios rápidos de stock, precio y activo
- ✅ 5.8 Perfumería: configuración del panel y lectura pública por slug

### ✅ Etapa 6 — API REST
Controllers + tests, manejo global de errores, Swagger.
Errores con `ProblemDetail` (D-023). La seguridad mínima se adelanta (D-024): los controllers del panel reciben `UsuarioActual` y se prueban con `@WebMvcTest`; hasta la Etapa 7 `/api/admin/**` responde 401 porque todavía no hay login.
- ✅ 6.1 Manejo global de errores con `ProblemDetail` (D-023) y su test
- ✅ 6.2 Seguridad mínima: Spring Security, `UsuarioActual` y reglas por ruta (D-024)
- ✅ 6.3 Marcas y tipos de producto: controllers del panel y tests
- ✅ 6.4 Categorías: controller del panel y tests
- ✅ 6.5 Productos: controller del panel (CRUD, paginación y cambios rápidos) y tests
- ✅ 6.6 Perfumería: configuración del panel y endpoint público por slug, con tests
- ✅ 6.7 Swagger / OpenAPI con springdoc (D-012, D-026)

### ✅ Etapa 7 — Seguridad y multi-tenant
Login con JWT (D-002): `POST /api/auth/login`, contraseñas con BCrypt, `JwtFiltro` que completa `UsuarioActual` desde el token, CORS para el frontend. Las reglas por ruta y `UsuarioActual` ya vienen de la Etapa 6 (D-024). Tests de login, token inválido o vencido, y aislamiento entre perfumerías de punta a punta.
El login usa `PasswordEncoder` directo, sin `AuthenticationManager` (D-027). Cualquier login fallido responde el mismo 401. Un token inválido en una ruta pública se ignora.
- ✅ 7.1 jjwt y `JwtService` (generar y validar), clave por variable de entorno
- ✅ 7.2 Login: `PasswordEncoder` BCrypt, `AuthService`, `AuthController` y tests (D-027)
- ✅ 7.3 `JwtFiltro` en `SecurityConfig` y tests
- ✅ 7.4 CORS con orígenes por variable de entorno y tests
- ✅ 7.5 Test de punta a punta: login y aislamiento entre perfumerías contra MySQL

### ✅ Etapa 8 — Base del frontend
Proyecto Next.js (D-001), arquitectura, routing, servicios de API.
Estilos con CSS Modules, tests con Vitest + React Testing Library, ESLint de Next (D-028). El login del panel se adelanta acá porque cierra lo de la Etapa 7; los listados y formularios siguen en la Etapa 10.
- ✅ 8.1 Proyecto Next.js 16 en `frontend/` (JavaScript, App Router, `src/`), variables de entorno y D-028
- ✅ 8.2 Vitest + React Testing Library y primer test (`npm test`); archivos con JSX en `.jsx` (D-028)
- ✅ 8.3 Cliente de la API (`services/api.js`): URL por variable de entorno, errores `ProblemDetail` (D-023), token del panel, y tests
- ✅ 8.4 Rutas: `/[slug]` con la perfumería desde la API, 404 si no existe, metadatos SEO; `/admin` reservado (D-004)
- ✅ 8.5 Login del panel: contexto de sesión con el token (D-002), `/admin/login` y protección de `/admin`
- ✅ 8.6 Estilos base: variables CSS, mobile-first y color principal de la perfumería

### ✅ Etapa 9 — Catálogo público
Listado, filtros, búsqueda, paginación, detalle, SEO básico por página.
La búsqueda no distingue mayúsculas ni tildes ("DIOR" encuentra "Dior", "lancome" encuentra "Lancôme") y acepta texto parcial ("sauv" encuentra "Sauvage"). Lo resuelve la collation `ai_ci` (D-015); se cubre con un test de repositorio contra MySQL.
Consulta con JPA Specifications (D-031). Fuera de esta etapa: botón de WhatsApp e imágenes reales (Etapa 11; sin imagen se muestra un placeholder), carrito (Etapa 12).
- ✅ 9.1 Consulta del listado público con filtros (Specifications) y test contra MySQL (D-031)
- ✅ 9.2 `ProductoPublicoService`: DTO público, orden público, detalle por slug, perfumería o producto inactivo → 404, y tests
- ✅ 9.3 Controller público de productos (listado con filtros y detalle) y tests
- ✅ 9.4 Categorías y marcas públicas (menú, opciones de filtro y categoría por slug) y tests
- ✅ 9.5 Frontend: service público, tarjeta de producto y grilla paginada en `/[slug]`; marcas y productos en la demo
- ✅ 9.6 Frontend: búsqueda, filtros y orden en la URL (formulario GET), `noindex` con filtros
- ✅ 9.7 Frontend: página de categoría `/[slug]/categorias/[categoria]`
- ✅ 9.8 Frontend: detalle de producto `/[slug]/productos/[producto]` con metadatos, canonical y Open Graph (D-033)
- ✅ 9.9 `sitemap.xml` y `robots.txt`, con canonical en el inicio y las categorías (D-034)

### ✅ Etapa 10 — Panel administrativo
CRUD de productos, marcas y categorías; stock; configuración de la perfumería.
Los endpoints del panel ya existen desde las etapas 5 a 7: esta etapa es del frontend. Cada pantalla carga sus datos con `useDatosPanel` (D-035).
- ✅ 10.1 Base del panel: menú de secciones y hook `useDatosPanel` (D-035)
- ✅ 10.2 Marcas y tipos de producto: lista editable compartida y errores por campo (`CampoTexto`)
- ✅ 10.3 Categorías: misma lista editable con descripción opcional (`FormularioRecurso`)
- ✅ 10.4 Productos: listado paginado con orden y cambios rápidos de stock, precio y activo
- ✅ 10.5 Productos: búsqueda por nombre o marca en el listado del panel (backend + frontend, D-031)
- ✅ 10.6 Productos: formulario de crear y editar (`/admin/productos/nuevo` y `/admin/productos/[id]`), y eliminar
- ✅ 10.7 Configuración de la perfumería, con el estado de los formularios grandes en `useFormularioPanel`

### ✅ Etapa 11 — Imágenes
Servicio de imágenes. Sin botón de consulta por WhatsApp ni pedido por WhatsApp desde el carrito (D-036): el catálogo empuja a comprar.
Imágenes con Cloudinary subidas a través del backend (D-003); necesita la cuenta y `CLOUDINARY_URL`.
- ✅ 11.1 Quitar la consulta por WhatsApp y `comportamiento_sin_stock` (migración V2, D-036)
- ✅ 11.2 Backend: Cloudinary (`CloudinaryConfig` con `CLOUDINARY_URL`) e `ImagenService` con validación de formato y tamaño, errores 400, 413 y 502
- ✅ 11.3 Backend: subir y quitar la imagen de un producto (`/api/admin/productos/{id}/imagen`); la anterior se borra después del commit (`ImagenDescartada`)
- ✅ 11.4 Backend: subir y quitar el logo de la perfumería (`/api/admin/perfumeria/logo`)
- ✅ 11.5 Frontend: imágenes reales en el catálogo y logo en el encabezado, con transformaciones de Cloudinary, `alt` y carga diferida (D-037)
- ✅ 11.6 Frontend: subir y quitar la foto del producto y el logo desde el panel (`CampoImagen`, se guarda al elegir el archivo)

### ✅ Etapa 12 — Carrito y pedidos
Migración de Flyway con pedidos, items, pagos y credenciales. Botones "Comprar" y "Agregar al carrito" y carrito en el navegador (D-036). Creación de pedidos con precios y stock de la base, vencimiento a los 30 minutos (`@Scheduled`), página pública del pedido. Panel: listado, detalle y cambios de estado. Tests de cálculo de totales, transiciones de estado y aislamiento.
La migración crea las cuatro tablas, pero las entidades de pagos y credenciales se escriben en la Etapa 13, cuando se usan. Sin Mercado Pago todavía, confirmar el carrito crea el pedido y lleva a su página en `PENDIENTE_PAGO`; la Etapa 13 suma la redirección a Mercado Pago y oculta los botones de compra si la perfumería no lo tiene configurado (D-036).
- ✅ 12.1 Migración V3 (pedidos, items, pagos y credenciales), entidades `Pedido` e `ItemPedido`, enums, repositorio y test de aislamiento contra MySQL
- ✅ 12.2 Crear pedido: DTOs, código aleatorio, precios y stock de la base, total, y tests
- ✅ 12.3 Controller público: crear pedido y consultarlo por código sin datos del comprador, y tests
- ✅ 12.4 Vencimiento a los 30 minutos con `@Scheduled`, y producto con pedidos → 409 al eliminarlo
- ✅ 12.5 Panel (backend): listado paginado con filtro por estado, detalle y cambios de estado válidos, y tests
- ✅ 12.6 Frontend: carrito en el navegador, botones "Comprar" y "Agregar al carrito", y página del carrito
- ✅ 12.7 Frontend: datos del comprador, creación del pedido y página pública del pedido
- ✅ 12.8 Frontend: pedidos en el panel (listado, detalle y cambios de estado)

### ✅ Etapa 13 — Pagos con Mercado Pago
Credenciales cifradas por perfumería y su pantalla en el panel. Preferencia de Checkout Pro, webhook con validación de firma, consulta del pago a la API, idempotencia y descuento de stock. Todo probado en modo prueba (sandbox) con usuarios de prueba de Mercado Pago. Tests del webhook: duplicado, monto distinto, sin stock, pago tardío, firma inválida, perfumería equivocada.
El flujo ya está definido en modelo-datos.md ("Flujo del pago y descuento de stock") y en D-016 a D-018; las tablas existen desde la V3. Integración en D-038: el SDK queda detrás de una clase propia con el token de la perfumería en cada llamada (nunca la configuración global), la preferencia se crea en un endpoint aparte y el webhook responde 401, 200 o 5xx según si reintentar sirve. Los tests no necesitan la clave de cifrado real: usan un valor fijo de application-test.yml, como JWT_SECRETO.
Sin túnel: acá se prueban la preferencia y el pago en modo prueba, y el webhook con tests. El webhook real se prueba en la Etapa 15, con el backend deployado.
- ✅ 13.1 Cifrado AES-GCM de las credenciales (clave en `CREDENCIALES_CLAVE`), entidad `CredencialesMercadoPago`, repositorio y tests
- ✅ 13.2 Credenciales en el panel (backend, `/api/admin/mercadopago`): guardar y consultar sin devolver nunca los valores (solo configurado, modo y activo), `pagosHabilitados` en la perfumería pública, y tests de aislamiento
- ✅ 13.3 Frontend: pantalla de Mercado Pago en el panel (`/admin/mercadopago`), y catálogo sin botones de compra ni carrito si la perfumería no tiene pagos habilitados (D-036)
- ✅ 13.4 SDK de Mercado Pago 3.7.0 (D-012) detrás de una clase propia; preferencia de Checkout Pro (`external_reference`, vencimiento, sin efectivo, URLs de retorno y del webhook) y endpoint público para pagar un pedido pendiente, con tests
- ✅ 13.5 Frontend: confirmar el carrito lleva a Mercado Pago, y "Pagar con Mercado Pago" en la página del pedido mientras está pendiente
- ✅ 13.6 Webhook: entidad `Pago`, validación de la firma (`x-signature`) con el secreto de la perfumería (SDK, D-039), y tests de firma válida, inválida y ausente
- ✅ 13.7 Webhook (`POST /api/publico/webhooks/mercadopago/{perfumeriaId}`): consulta del pago a la API, upsert por `mp_pago_id`, transición con el pedido y los productos bloqueados, descuento de stock, reembolso y contracargo, y tests (duplicado, monto distinto, sin stock, pago tardío, pedido cancelado, perfumería equivocada)
- ✅ 13.8 Test contra MySQL: el mismo pago aprobado procesado dos veces a la vez descuenta el stock una sola vez (y dos pedidos que compiten por el mismo stock)
- ✅ 13.9 Pagos en el detalle del pedido del panel (backend y frontend)
- ✅ 13.10 Prueba manual en modo prueba con usuarios de prueba de Mercado Pago (pago aprobado y rechazado), y guía con los resultados en docs/mercadopago-pruebas.md

### ⬜ Etapa 14 — Docker
Backend + MySQL con docker compose (si se confirma que aporta valor).

### ⬜ Etapa 15 — Deploy
El webhook necesita una URL pública con HTTPS: los pagos se terminan de probar acá, con el backend deployado (pasos en docs/mercadopago-pruebas.md: webhook real, vuelta al sitio y reembolso).

### ⬜ Etapa 16 — Migración del primer cliente
Script único de importación desde Firebase (productos, marcas, categorías, imágenes; cómo leer Firebase se decide en esta etapa). Conteo de stock con el cliente (D-017). Credenciales de Mercado Pago en producción y una compra real de punta a punta. Recién después, el cliente deja el sitio actual. Antes de empezar: resolver la pregunta abierta del dominio propio (spec.md).

### ⬜ Etapa 17 — Portfolio
README profesional, capturas, descripción para GitHub y CV, preparación para entrevista.

**Por qué este orden**: carrito y pagos van después del catálogo y del panel porque se apoyan en ellos (productos, stock, configuración, login); hacerlos antes obligaría a construir sobre algo que todavía no existe. Van antes del deploy para salir con el flujo de compra completo. La migración va después del deploy porque necesita el sitio online, el webhook público y Mercado Pago en producción.

## MVP
Objetivo: algo funcionando, deployado y usado por el primer cliente. Nada de la segunda versión hasta que el cliente esté migrado.

**Backend**
- Perfumerías creadas por script SQL (Flyway), sin registro ni panel de superadmin (D-010).
- Login de administrador con un único rol (ROLE_ADMIN). Cada usuario pertenece a una perfumería.
- CRUD de productos, marcas, categorías y tipos de producto, siempre filtrado por la perfumería del usuario autenticado.
- Configuración de la perfumería: nombre, logo, descripción, WhatsApp, Instagram, dirección, color principal, título y descripción SEO.
- Endpoints públicos por slug (D-004): datos de la perfumería, listado paginado con búsqueda por nombre, filtros (marca, categoría, género, rango de precio) y orden (precio, nombre), detalle de producto.
- Subida de imágenes a un servicio externo (D-003); en MySQL solo la URL y su identificador.
- Errores uniformes, Bean Validation, Swagger, tests de services y controllers, tests de aislamiento entre perfumerías.
- Stock por cantidad (D-017). Pedidos sin cuenta de cliente, pago con Mercado Pago Checkout Pro, webhook idempotente y descuento de stock al confirmar el pago (D-016). Credenciales de Mercado Pago cifradas por perfumería (D-018).

**Catálogo público**
- Inicio de la perfumería, listado con filtros y paginación, página por categoría, detalle de producto.
- "Sin stock" visible y sin botones de compra.
- "Comprar" y "Agregar al carrito"; el carrito se paga con Mercado Pago (D-036). Página del pedido por código. Después de pagar, "Coordinar entrega por WhatsApp".
- Renderizado en el servidor (D-001). SEO básico: título y meta description únicos, canonical, URLs estables, `noindex` en búsquedas y filtros, sitemap.xml, robots.txt, Open Graph.
- Mobile-first, imágenes con proporción uniforme, texto alternativo y carga diferida.

**Panel administrativo**
- Login; listados y formularios de productos, marcas, categorías y tipos; cambio rápido de stock y precio; subida de imagen; configuración de la perfumería.
- Pedidos: listado, detalle y cambios de estado. Configuración de credenciales de Mercado Pago.

**Infraestructura**
- docker compose solo para MySQL local.
- Deploy con el primer cliente en producción y una perfumería de ejemplo para mostrar el multi-tenant.

## Segunda versión
- Subdominios y dominios propios por perfumería, con redirecciones 301 desde la URL con slug.
- Panel de superadmin para crear perfumerías y usuarios; más roles.
- Variantes de un mismo perfume (varios ml en una misma ficha) (D-007).
- Notas olfativas normalizadas y filtro por nota.
- JSON-LD (Product, BreadcrumbList y LocalBusiness si hay datos); horarios.
- Search Console y analítica configurables por perfumería.
- Varias imágenes por producto, productos destacados, importación masiva por CSV.
- Recuperación de contraseña; refresh tokens.
- Caché de páginas públicas; respuesta 410 para productos eliminados.
- Conexión con Mercado Pago por OAuth (D-018); emails de confirmación de pedido; consulta por WhatsApp en cada producto y pedido por WhatsApp desde el carrito (D-036); costo de envío calculado; cuentas de cliente.
