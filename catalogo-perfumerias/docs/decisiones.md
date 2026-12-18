# Decisiones técnicas

Registro de cada decisión importante: qué se eligió, qué alternativas había y por qué.
Sirve para que Claude no vuelva a discutir lo ya decidido y como guion para entrevistas.

Formato:

## D-XXX — Título
- **Estado**: pendiente / decidida / reemplazada por D-YYY
- **Contexto**: qué problema hay que resolver
- **Alternativas**: opciones consideradas, con ventajas y desventajas
- **Decisión**: qué se eligió
- **Por qué**: razones (en mis palabras, como lo explicaría en una entrevista)

---

## D-001 — Tecnología del frontend público y SEO
- **Estado**: decidida (Etapa 2)
- **Contexto**: el SEO es parte del producto y los buscadores deben ver el contenido de productos y categorías sin depender de JavaScript. Una SPA con React + Vite no lo resuelve sola.
- **Alternativas**:
  1. Next.js para el catálogo público + Spring Boot como API. Mejor SEO; suma una tecnología nueva.
  2. React + Vite con prerenderizado de páginas públicas. Más simple; limitado si el catálogo cambia seguido.
  3. Spring Boot renderiza el catálogo público (Thymeleaf) y React solo para el panel admin. Aprovecha Java; menos común.
- **Decisión**: opción 1. Next.js (App Router) con JavaScript, una sola app en `frontend/` para catálogo público y panel admin.
  - Catálogo público: Server Components que llaman a la API de Spring (URL por variable de entorno) y devuelven HTML completo. Título, descripción, sitemap y robots con las funciones del framework. Render dinámico, sin ISR ni Server Actions en el MVP.
  - Panel admin: componentes cliente (`"use client"`) que llaman a la API desde el navegador con el token.
  - Next no tiene lógica de negocio: solo muestra datos y arma URLs.
- **Por qué**: el renderizado en el servidor resuelve el SEO sin trucos y es React, que iba a usar igual. Una sola tecnología de frontend. La opción 2 no sirve porque el catálogo cambia seguido y es multi-tenant (habría que reconstruir en cada cambio); la 3 deja dos frontends distintos.

## D-002 — Autenticación: JWT o sesión
- **Estado**: decidida (Etapa 2)
- **Contexto**: el panel admin necesita login, y frontend y API se deployan en dominios distintos.
- **Alternativas**:
  1. JWT en header `Authorization: Bearer`. Sin estado en el servidor y simple entre dominios; no se puede revocar antes de que venza.
  2. Sesión con cookie `JSESSIONID`. Revocación inmediata; entre dominios exige CORS con credenciales, `SameSite=None` y CSRF, y guarda estado en el servidor.
- **Decisión**: JWT firmado con HS256, con la librería jjwt y un filtro propio. Vence a las 8 h, sin refresh token en el MVP. El frontend lo guarda en `localStorage`.
- **Cómo funciona**:
  1. `POST /api/auth/login` con email y contraseña; Spring Security compara contra el hash BCrypt.
  2. Si es correcta, se genera un JWT con `sub` = id de usuario y vencimiento; la clave secreta sale de una variable de entorno.
  3. El frontend manda el token en cada request: `Authorization: Bearer <token>`.
  4. `JwtFiltro` verifica firma y vencimiento, carga el usuario desde la base (rechaza usuarios desactivados) y lo registra en el `SecurityContext`.
  5. `SecurityConfig`: `/api/auth/login` y `/api/publico/**` abiertos; `/api/admin/**` exige `ROLE_ADMIN`; sin token o con token inválido → 401.
  6. Los services obtienen la perfumería del usuario autenticado (`UsuarioActual.getPerfumeriaId()`), nunca de la URL ni del body.
  7. El layout de `/admin` redirige al login si no hay token. Es solo comodidad: la seguridad está en el backend.
- **Detalle (Etapa 7)**:
  - El token lleva solo `sub` (id del usuario), `iat` y `exp`. La perfumería y el rol se leen de la base en cada request, así nunca quedan desactualizados en un token vigente.
  - La clave (`JWT_SECRETO`) es Base64 de al menos 32 bytes (256 bits, el mínimo de HS256). Si falta, no es Base64 o es corta, la aplicación no arranca: no hay clave por defecto que pueda llegar a producción.
  - Un token vencido, mal firmado, sin firma (`alg: none`) o malformado se trata igual que no tener token. Decide la regla de la ruta: 401 en el panel, nada en el catálogo público.
  - `JwtFiltro` no es un bean: lo crea `SecurityConfig` con `new` y lo agrega antes de `UsernamePasswordAuthenticationFilter`. Un `Filter` registrado como bean, Spring Boot lo agrega también como filtro del servidor y correría dos veces, una de ellas fuera de Spring Security.
  - CORS para `/api/**` con orígenes exactos desde `CORS_ORIGENES` (separados por coma). Sin la variable no se acepta ninguno (falla cerrado); el perfil dev usa `http://localhost:3000`. Métodos del panel, headers `Authorization` y `Content-Type`, `Location` expuesto, sin `allowCredentials` porque no hay cookies. Va dentro de Spring Security para que el preflight (sin token) no termine en 401. Solo lo usa el panel: el catálogo público llama a la API desde el servidor de Next, sin header `Origin`.
  - En los `@WebMvcTest`, la anotación `@SeguridadDePrueba` importa `SecurityConfig` y mockea `JwtService` y `UsuarioRepository`, las dependencias del filtro.
- **Por qué**: con dominios distintos un header es mucho más simple que cookies entre sitios. Cargar el usuario en cada request mitiga la falta de revocación. jjwt con filtro propio se puede explicar línea por línea, a diferencia de `oauth2-resource-server`, que resuelve casi todo por configuración. El riesgo de `localStorage` es XSS: React escapa el contenido y no se usa `dangerouslySetInnerHTML`. Una cookie httpOnly gestionada por Next queda para la segunda versión.

## D-003 — Servicio de imágenes
- **Estado**: decidida (Etapa 2)
- **Contexto**: MySQL guarda solo la URL; las imágenes tienen que verse uniformes y optimizadas aunque las originales tengan distintas proporciones.
- **Alternativas**:
  1. Cloudinary. Transforma desde la URL (recorte, tamaño, WebP/AVIF, calidad) con CDN; plan gratuito suficiente. Es un servicio externo más.
  2. Firebase Storage. Gratis al principio; no transforma y trae el ecosistema Firebase para una sola función.
  3. AWS S3. Estándar; no transforma, e IAM y facturación son complejos para este proyecto.
  4. Disco del servidor. Sin servicios externos; en hostings gratuitos el disco se borra en cada deploy.
- **Decisión**: Cloudinary con el SDK oficial (`com.cloudinary:cloudinary-http5`) y subida a través del backend:
  1. El admin sube el archivo a `POST /api/admin/productos/{id}/imagen`.
  2. El backend valida tipo (jpg, png, webp) y tamaño (máximo 5 MB) y lo sube con la clave secreta (variable de entorno).
  3. Guarda `imagen_url` e `imagen_id`; si había una imagen anterior, la borra de Cloudinary.
  4. El frontend pide la imagen con transformación en la URL, por ejemplo `c_fill,ar_1:1,w_600,f_auto,q_auto`.
  - Implementación (Etapa 11): `ImagenService` es lo único que conoce el SDK; `CloudinaryConfig` arma el cliente desde `CLOUDINARY_URL` (obligatoria, como `JWT_SECRETO`) con URLs https.
  - El formato se valida por los primeros bytes del archivo (JPG, PNG o WEBP), no por el Content-Type ni la extensión, que los elige quien sube. Cloudinary vuelve a filtrar con `allowed_formats`.
  - El límite de 5 MB lo aplica Spring (`spring.servlet.multipart.max-file-size`): el archivo se rechaza con 413 antes del controller. Formato inválido o archivo vacío → 400; Cloudinary caído o mal configurado → 502, con la causa solo en el log.
  - Cada perfumería tiene su carpeta: `perfumerias/{id}/productos` y `perfumerias/{id}/logo`.
  - Si borrar la imagen anterior falla, se loguea y la operación sigue: la base ya quedó bien, y una imagen huérfana en Cloudinary no rompe nada.
  - La imagen reemplazada, quitada o de un producto eliminado se borra después del commit: el service publica `ImagenDescartada` y `ImagenService` la atiende con `@TransactionalEventListener(AFTER_COMMIT)`. Si se borrara antes y la base fallara, el producto apuntaría a una imagen inexistente; con rollback no se borra nada. El caso inverso (se subió la nueva y la base falló) deja una huérfana, que no rompe nada.
  - Endpoints: `POST /api/admin/productos/{id}/imagen` (multipart, parte `archivo`) y `DELETE` en la misma ruta; los dos devuelven el producto. El producto se busca antes de subir: uno de otra perfumería da 404 sin tocar Cloudinary.
  - Panel: `CampoImagen` sube apenas se elige el archivo (otro endpoint, fuera del botón "Guardar" del formulario), con vista previa recortada como en el catálogo. Revisa los 5 MB antes de subir solo para no hacer esperar al admin; el backend decide. `llamarApi` manda un `FormData` sin `Content-Type`, así el navegador pone el de multipart con su separador. La foto de un producto se sube después de crearlo, porque la ruta necesita su id.
  - El logo sigue el mismo flujo en `POST` y `DELETE /api/admin/perfumeria/logo`, sin id en la ruta: siempre es el de la perfumería del usuario (D-021). Devuelven la configuración.
- **Por qué**: las transformaciones por URL resuelven la proporción uniforme y la optimización sin código propio. Subir a través del backend mantiene la clave secreta en el servidor. La subida directa desde el navegador con firma queda para más adelante.

## D-004 — Cómo se identifica la perfumería en el catálogo público
- **Estado**: decidida (Etapa 1)
- **Contexto**: el catálogo público atiende a varias perfumerías y cada request tiene que saber de cuál se trata.
- **Alternativas**:
  1. Slug en la ruta (`/{slug}/...`). Simple, un solo dominio y un solo certificado; el valor SEO queda en el dominio de la plataforma.
  2. Subdominio (`{slug}.dominio.com`). Más prolijo; requiere DNS comodín y resolver la perfumería por el host.
  3. Dominio propio por cliente. Lo mejor para el cliente; requiere configurar DNS y SSL por cliente.
- **Decisión**: slug en la ruta en el MVP: `/{slug}/productos/{producto}`, `/{slug}/categorias/{categoria}`. Subdominio y dominio propio en la segunda versión, con redirecciones 301.
- **Por qué**: es lo más simple de construir, deployar y explicar, y alcanza para la demo. La ruta después del slug se mantiene igual en todos los esquemas para que migrar a dominio propio sea solo una redirección. Se reservan slugs como `admin` y `api`.

## D-005 — Idioma del código y la documentación
- **Estado**: decidida (Etapa 1)
- **Contexto**: hay que elegir un idioma único para código, base de datos, endpoints, docs y commits.
- **Alternativas**:
  1. Todo en inglés. Estándar en la industria; mezcla idiomas con el dominio del negocio.
  2. Todo en español, salvo términos del framework. Coincide con el dominio y con los clientes.
- **Decisión**: español en explicaciones, docs, commits, clases, métodos, variables, tablas, columnas y endpoints. En inglés solo lo propio del framework y las convenciones de Java/Spring: sufijos de capa (ProductoController, ProductoService, ProductoRepository, ProductoDTO), prefijos get/set/is y métodos heredados o derivados (findById, save, findByPerfumeriaId...).
- **Por qué**: el dominio (perfumería, notas, decants) se expresa mejor en español y el código queda alineado con la spec. Las consultas derivadas de Spring Data exigen el prefijo `findBy`, así que un método como `buscarPorCategoria()` va con `@Query` o en el service.
- **Ejemplos**: entidad Producto, tabla productos, columna perfumeria_id, endpoint /api/productos, commit "feat: agrega entidad Producto".

## D-006 — Modelo de stock
- **Estado**: reemplazada por D-017 (con pagos online hace falta cantidad para descontar)
- **Contexto**: el admin tiene que poder indicar si un producto está disponible, y nunca debe mostrarse como disponible algo que no lo está.
- **Alternativas**:
  1. Cantidad entera. Más información; si no se actualiza en cada venta, muestra como disponible algo agotado.
  2. Booleano `disponible`. Simple y fácil de mantener al día; no indica cuántas unidades quedan.
- **Decisión**: booleano `disponible` más `activo` (visible u oculto). La cantidad queda para la segunda versión si un cliente la pide.
- **Por qué**: las perfumerías venden por WhatsApp y no suelen llevar un conteo; un sí/no es más honesto y no se desactualiza.

## D-007 — Mismo perfume en varios tamaños
- **Estado**: decidida (Etapa 1)
- **Contexto**: un perfume puede venderse en varios ml (por ejemplo, frasco y decants de 5 y 10 ml).
- **Alternativas**:
  1. Cada tamaño es un producto distinto. Simple; duplica descripción y notas.
  2. Producto con variantes. Ficha única; suma una entidad y complejidad en filtros, precios y stock.
- **Decisión**: en el MVP cada tamaño es un producto con su propio slug. Variantes en la segunda versión.
- **Por qué**: evita una entidad extra y su lógica mientras se valida el producto; la duplicación es aceptable al principio.

## D-008 — Categoría vs. tipo de producto
- **Estado**: decidida (Etapa 1)
- **Contexto**: "Decants" y "Body Splash" aparecen tanto en categorías como en tipos, lo que genera confusión al cargar datos.
- **Decisión**: la categoría es cómo navega el cliente (Perfumes, Decants, Body Splash). El tipo es la presentación o concentración (EDP, EDT, Extrait de parfum, Body Splash, Decant). Ambas son tablas por perfumería, con valores iniciales cargados al crear la perfumería. El género es un enum (Hombre, Mujer, Unisex).
- **Por qué**: separa navegación de característica técnica; categorías y tipos se agregan sin tocar código, como pide la spec.

## D-009 — Eliminación de productos
- **Estado**: decidida (Etapa 1)
- **Contexto**: la spec pide no borrar productos por quedarse sin stock y un comportamiento coherente para usuarios y buscadores.
- **Alternativas**:
  1. Borrado lógico (marca de eliminado). Recuperable; obliga a filtrar en todas las consultas.
  2. Borrado físico cuando el admin elimina, más `activo` para ocultar. Simple.
- **Decisión**: borrado físico solo cuando el admin elimina; `activo = false` para ocultar; sin stock sigue visible con "Sin stock". Público: inactivo o eliminado → 404; agotado → 200. Eliminar una marca o categoría con productos → 409.
- **Actualización (D-016)**: eliminar un producto que aparece en algún pedido → 409. Para sacarlo del catálogo se usa `activo = false`.
- **Por qué**: `activo` ya cubre el caso de ocultar sin perder datos, así que el borrado lógico sería una segunda forma de hacer lo mismo. Un pedido es un registro de venta: borrar su producto rompería el historial.

## D-010 — Alta de perfumerías
- **Estado**: decidida (Etapa 1)
- **Decisión**: en el MVP las perfumerías y sus usuarios admin se crean con scripts SQL (Flyway). Panel de superadmin en la segunda versión.
- **Por qué**: para la demo alcanza con 2 perfumerías; un panel de superadmin agrega rol, pantallas y permisos sin aportar al MVP.

## D-011 — Estructura del repositorio
- **Estado**: decidida (Etapa 1)
- **Alternativas**: monorepo o un repositorio para backend y otro para frontend.
- **Decisión**: monorepo con `backend/`, `frontend/` y `docs/`.
- **Por qué**: un solo historial muestra la evolución completa del proyecto, y la documentación queda junto a ambos.

## D-012 — Dependencias aprobadas
- **Estado**: decidida (Etapa 2)
- **Contexto**: no se agregan dependencias sin aprobación explícita. Este es el registro de las aprobadas fuera del stack base.
- **Decisión**:
  - `io.jsonwebtoken:jjwt` 0.13.0 — generar y validar JWT (D-002). Son tres módulos: `jjwt-api` (el único que usa el código), `jjwt-impl` y `jjwt-jackson` (solo en ejecución). `jjwt-jackson` trae Jackson 2 (`com.fasterxml`), que convive con el Jackson 3 de Spring Boot 4 (`tools.jackson`) porque son paquetes distintos; Spring Boot gestiona la versión de ambos y la API sigue serializando con Jackson 3.
  - `com.cloudinary:cloudinary-http5` — subir y borrar imágenes en Cloudinary (D-003).
  - `com.mercadopago:sdk-java` 3.7.0 — crear preferencias de Checkout Pro y consultar pagos (D-016, D-038). La última al empezar la Etapa 13. Trae httpclient5 (Spring Boot gestiona su versión, la misma que usa Cloudinary) y gson; no loguea nada por defecto.
  - `org.springdoc:springdoc-openapi-starter-webmvc-ui` 3.2.0 — documentación OpenAPI y Swagger UI generadas desde los controllers (D-026). Se fija la 3.2.0 porque está compilada contra Spring Boot 4.1.2, la misma versión del proyecto; la 3.3.0 ya apunta a Spring Boot 4.2.
  - Frontend (D-028): `next`, `react` y `react-dom` (stack base, D-001); `eslint` y `eslint-config-next` (los trae `create-next-app`); `vitest`, `@vitejs/plugin-react`, `jsdom`, `@testing-library/react` y `@testing-library/dom` para los tests (Etapa 8.2).
- **Por qué**: cada una resuelve una decisión ya tomada y evita implementar a mano criptografía o un cliente HTTP.

## D-013 — Aislamiento de las relaciones entre tablas de una perfumería
- **Estado**: decidida (Etapa 3)
- **Contexto**: un producto referencia marca, categoría y tipo. Una FK simple (`marca_id → marcas.id`) no impide que apunte a una marca de otra perfumería.
- **Alternativas**:
  1. Validación en el service: buscar cada relación con `findByIdAndPerfumeriaId` y responder 404 si no pertenece a la perfumería del usuario. Simple de mapear en JPA; depende de que el service lo haga siempre.
  2. FK compuesta `(marca_id, perfumeria_id) → marcas(id, perfumeria_id)`. La base lo garantiza; en JPA obliga a mapear `perfumeria_id` dos veces con `insertable = false, updatable = false`, confuso de mantener.
- **Decisión**: opción 1, cubierta por los tests de aislamiento de cada service.
- **Por qué**: la regla multi-tenant ya exige que todo service filtre por perfumería; la validación es la misma consulta que se usa en el resto del CRUD. La FK compuesta sumaría una segunda barrera con un mapeo difícil de explicar.

## D-014 — Slugs de producto y categoría
- **Estado**: decidida (Etapa 3)
- **Contexto**: las URLs públicas (`/{slug}/productos/{producto}`, `/{slug}/categorias/{categoria}`) tienen que ser claras y estables para el SEO.
- **Alternativas**:
  1. Slug fijo: se genera al crear y no cambia al editar. URLs estables; puede quedar desactualizado si cambia mucho el nombre.
  2. Slug que se regenera al editar el nombre. Siempre coincide con el nombre; cambia la URL y se pierde la página indexada sin redirecciones 301.
- **Decisión**: opción 1. El backend lo genera desde el nombre (ej. `dior-sauvage-edp-100ml`), único por perfumería (`UNIQUE (perfumeria_id, slug)`), con sufijo `-2`, `-3`… si ya existe.
- **Por qué**: una URL que cambia rompe enlaces compartidos y resultados de Google; las redirecciones 301 quedan para la segunda versión.

## D-015 — Convenciones de la base de datos
- **Estado**: decidida (Etapa 3). D-036 quitó el comportamiento sin stock
- **Decisión**:
  - Enums (género, rol) como `VARCHAR` + `CHECK`, mapeados con `@Enumerated(EnumType.STRING)`.
  - Precio en `DECIMAL(12,2)`, sin columna de moneda.
  - Collation `utf8mb4_0900_ai_ci`.
  - Todas las FK con `ON DELETE RESTRICT`.
  - Email de usuario único en todo el sistema.
- **Por qué**:
  - El `ENUM` nativo de MySQL exige `ALTER TABLE` para sumar valores, y `ORDINAL` se rompe si cambia el orden del enum en Java.
  - `DOUBLE` redondea mal el dinero.
  - `ai_ci` hace que la búsqueda y la unicidad no distingan tildes ni mayúsculas ("cafe" = "Café", "Dior" = "dior").
  - `RESTRICT` es la última barrera si el service no detecta el 409 de D-009.
  - El login recibe solo email y contraseña, así que el email tiene que identificar a un único usuario.

## D-016 — Carrito, pedidos y pagos online con Mercado Pago
- **Estado**: decidida (antes de la Etapa 4). D-036 quitó el pedido por WhatsApp desde el carrito
- **Contexto**: el proyecto tiene su primer cliente real: una perfumería con un catálogo en Firebase y venta por WhatsApp, que quiere carrito y pago online. Muchos de sus clientes son de la zona y compran por WhatsApp; los envíos se coordinan con cada cliente.
- **Alternativas**:
  1. *Integración de pago*: Checkout Pro (redirige a Mercado Pago) o Checkout API/Bricks (formulario de tarjeta en el sitio). Checkout API da más control visual, pero los datos de tarjeta pasan por el sitio y aumenta la responsabilidad de seguridad.
  2. *Carrito*: en el navegador (`localStorage`) o en una tabla del servidor. La tabla solo sirve para carritos abandonados o multi-dispositivo, y sin cuentas de cliente no aporta.
  3. *WhatsApp*: reemplazarlo por el pago online o mantener los dos canales.
- **Decisión**:
  - Checkout Pro con el SDK oficial de Java (D-012). Sin medios de pago en efectivo.
  - Carrito en el navegador. Al confirmar, el backend recibe solo `productoId` + `cantidad`, toma precios y stock de la base y crea el pedido.
  - Compra sin cuenta: nombre, email, teléfono, retiro o envío y dirección quedan en el pedido. El envío no se cobra en el sitio: se coordina por WhatsApp.
  - El pedido vence a los 30 minutos sin pago.
  - Un solo canal: el carrito se paga con Mercado Pago. Sin Mercado Pago configurado no se muestran los botones de compra (D-036).
  - El pedido se marca pagado solo por el webhook, consultando el pago a la API de Mercado Pago; el webhook es idempotente (`mp_pago_id` único + transición de estado con el pedido bloqueado).
- **Por qué**: Checkout Pro deja los datos de tarjeta fuera del sistema y es lo más simple de integrar y explicar. El carrito en el navegador evita una tabla que no resuelve nada, y recalcular en el backend cierra la puerta a precios manipulados. Se excluye el efectivo porque se acredita horas o días después, cuando el pedido ya venció.

## D-017 — Stock por cantidad y descuento al confirmar el pago
- **Estado**: decidida (antes de la Etapa 4). Reemplaza a D-006.
- **Contexto**: con pagos online no alcanza un sí/no: hay que saber si quedan unidades y descontarlas al vender.
- **Alternativas**:
  1. Reservar stock al crear el pedido y devolverlo si vence. No hay sobreventa; necesita una tarea que libere reservas y los carritos abandonados bloquean stock 30 minutos.
  2. Descontar al confirmarse el pago. Más simple; entre la creación y el pago otro comprador puede llevarse la última unidad.
- **Decisión**: opción 2. `productos.stock INT UNSIGNED`; "Sin stock" es `stock = 0`. Al crear el pedido se valida que haya stock, pero no se descuenta. Al aprobarse el pago, con el pedido y los productos bloqueados, se descuenta todo o nada. Si no alcanza o el monto no coincide, el pedido queda `REQUIERE_REVISION` para que el admin reembolse o consiga el producto. Un reembolso no devuelve stock automáticamente.
- **Migración del cliente**: hoy solo tiene disponible/no disponible. No disponible → `stock = 0`; disponible → la cantidad que informe el cliente en un conteo antes de salir en vivo, o `stock = 1` si no hay dato (nunca se vende más de una unidad sin que el admin lo confirme).
- **Por qué**: con el volumen de una perfumería, la sobreventa es rara, y el caso queda visible en lugar de perderse. La reserva sumaría una tarea programada y estados intermedios para un problema que casi no ocurre. Los decants tienen su propio stock (D-007) y el admin lo ajusta al abrir o terminar un frasco.

## D-018 — Credenciales de Mercado Pago por perfumería
- **Estado**: decidida (antes de la Etapa 4)
- **Contexto**: cada perfumería cobra en su propia cuenta de Mercado Pago, así que la plataforma necesita guardar un access token y un secreto de webhook por perfumería, sin que se filtren.
- **Alternativas**:
  1. El admin carga el access token y el secreto de su aplicación de Mercado Pago; se guardan cifrados. Simple; el admin tiene que crear la aplicación en Mercado Pago (lo hacemos nosotros en la puesta en marcha).
  2. OAuth de Mercado Pago (modo marketplace): la perfumería conecta su cuenta con un clic. Mejor experiencia; suma flujo OAuth, renovación de tokens y registro como marketplace.
  3. Variables de entorno por perfumería. No escala: cada cliente nuevo exige redeployar.
- **Decisión**: opción 1. Tabla `credenciales_mercadopago` (1 a 1 con perfumería), separada de `perfumerias`. Token y secreto cifrados con AES-GCM (`javax.crypto`, sin dependencias) con una clave de variable de entorno. La API nunca los devuelve: solo "configurado sí/no" y el modo (`PRUEBA` o `PRODUCCION`). El webhook lleva el id de la perfumería en la URL para saber qué credenciales usar; la firma y la búsqueda del pedido por perfumería impiden mezclar datos.
- **Por qué**: si alguien obtiene un dump de la base, no obtiene los tokens. La tabla aparte evita que un error de mapeo exponga secretos en un DTO público. OAuth queda para la segunda versión, cuando haya varios clientes cobrando.

## D-019 — Versión de Java y base de datos local
- **Estado**: decidida (Etapa 4)
- **Contexto**: hay que fijar la versión de Java del proyecto y cómo se corre MySQL en desarrollo.
- **Alternativas**:
  1. Java 21 LTS: el más usado en empresas hoy.
  2. Java 25 LTS: la última LTS, soportada por Spring Boot 4.
  3. MySQL con Docker (docker compose) o MySQL Server instalado en la máquina.
- **Decisión**: Java 25 LTS (Eclipse Temurin) con Spring Boot 4.1, y MySQL Server 8.4 LTS instalado localmente, sin Docker por ahora. Las credenciales locales van en `backend/.env` (en `.gitignore`), que Spring lee con `spring.config.import`; en producción son variables de entorno.
- **Por qué**: ambas son versiones LTS con soporte largo. Instalar MySQL directamente es lo más simple para empezar; docker compose se reevalúa en la Etapa 14. Sin Docker no se usa Testcontainers: los tests que necesitan base corren contra una base `catalogo_test` en el MySQL local.

## D-020 — Datos de demo solo en desarrollo
- **Estado**: decidida (Etapa 4)
- **Contexto**: las migraciones de Flyway corren en todos los ambientes. Unos datos de demo en `db/migration` crearían en producción perfumerías de ejemplo y un usuario admin con contraseña conocida (su hash está en Git).
- **Alternativas**:
  1. Migración `V2` en `db/migration`: la demo llega a producción y hay que limpiarla a mano.
  2. Migración versionada en otra carpeta: su número choca con el de las migraciones reales del esquema (dos `V2` en desarrollo).
  3. Migración repetible en otra carpeta, activada por perfil.
- **Decisión**: los datos de demo van en `db/demo/R__datos_demo.sql`, idempotente (`INSERT ... ON DUPLICATE KEY UPDATE` sobre las claves `UNIQUE`). El perfil `dev` (`application-dev.yml`) agrega `classpath:db/demo` a `spring.flyway.locations`. Sin el perfil (producción y tests) no se cargan. Contiene 2 perfumerías con un admin cada una (contraseña `demo1234`) y sus categorías y tipos iniciales.
- **Por qué**: producción queda limpia, la demo corre siempre después del esquema completo y crece con él, y no suma dependencias. Completa D-010: la perfumería del cliente real se carga con su propio script en el deploy.

## D-021 — Cómo reciben los services la perfumería
- **Estado**: decidida (Etapa 5)
- **Contexto**: los services del panel filtran todo por perfumería, pero Spring Security llega recién en la Etapa 7. Hay que decidir de dónde sacan el `perfumeriaId`.
- **Alternativas**:
  1. Parámetro explícito: cada método recibe `Long perfumeriaId` (ej. `marcaService.obtener(id, perfumeriaId)`). El controller lo obtiene de `UsuarioActual` (D-002).
  2. El service lee el usuario autenticado del `SecurityContext`. Menos parámetros; ata el service a Spring Security y los tests unitarios tienen que simular un usuario logueado.
- **Decisión**: opción 1. El `perfumeriaId` nunca sale del request: en el panel lo pone el controller desde el usuario autenticado; en el catálogo público, desde la perfumería encontrada por slug.
- **Por qué**: el service queda independiente de la seguridad y el aislamiento se prueba directo: se llama con la perfumería B y se espera 404. La regla "la perfumería sale del usuario autenticado" se cumple en un único lugar del controller.

## D-022 — DTOs y mappers
- **Estado**: decidida (Etapa 5)
- **Contexto**: las entidades nunca salen de la API; hace falta convertir entre entidades y DTOs de request y response.
- **Alternativas**:
  1. MapStruct: genera los mappers en compilación. Dependencia nueva y código generado difícil de seguir.
  2. Mappers a mano: un `@Component` por entidad (`MarcaMapper`) con métodos `aResponse` y `aEntidad`/`actualizar`.
- **Decisión**: opción 2. DTOs como `record` de Java: `MarcaRequestDTO` (crear y editar, si los campos coinciden) y `MarcaResponseDTO`. Las anotaciones de Bean Validation van en los DTOs de request, con los largos de la V1; se prueban con `@WebMvcTest` en la Etapa 6.
- **Por qué**: con cinco entidades los mappers a mano son pocas líneas, se leen y se depuran sin magia, y no suman dependencias. Los records son inmutables y sin getters/setters escritos a mano.

## D-023 — Formato de los errores de la API
- **Estado**: decidida (Etapa 6)
- **Contexto**: todos los errores tienen que llegar con el mismo formato, para que el frontend los muestre sin casos especiales.
- **Alternativas**:
  1. `ProblemDetail` (RFC 9457), que ya trae Spring: `{type, title, status, detail, instance}` con `Content-Type: application/problem+json`.
  2. DTO propio (`ErrorResponseDTO` con status, mensaje, errores y fecha). Nombres a medida; reinventa un estándar.
- **Decisión**: opción 1. Un `@RestControllerAdvice` (`ManejadorGlobalErrores`) que extiende `ResponseEntityExceptionHandler`:
  - `RecursoNoEncontradoException` → 404; `ConflictoException` → 409.
  - Validación → 400 con la propiedad extra `errores` (campo → primer mensaje).
  - JSON mal formado o valor inválido → 400.
  - `DataIntegrityViolationException` → 409 con un texto genérico, sin el mensaje de MySQL.
  - Cualquier otra excepción → 500 genérico; el detalle va solo al log.
- **Por qué**: es un estándar que Spring, Swagger y los clientes HTTP ya entienden, y no suma dependencias. Extender `ResponseEntityExceptionHandler` hace que los errores propios de Spring MVC (405, 415, ruta inexistente) salgan con el mismo formato sin escribirlos a mano. Los mensajes de la base y los stack traces nunca se devuelven: revelan tablas, restricciones y código.

## D-024 — Seguridad mínima antes del login
- **Estado**: decidida (Etapa 6)
- **Contexto**: los controllers del panel se escriben en la Etapa 6 y necesitan la perfumería del usuario autenticado (D-021), pero el login con JWT llega en la Etapa 7.
- **Alternativas**:
  1. Pasar el `perfumeriaId` en un header o parámetro temporal hasta tener login. Rompe la regla multi-tenant (la perfumería nunca sale del cliente) y obliga a reescribir los controllers y sus tests en la Etapa 7.
  2. Dejar los controllers sin seguridad y agregarla toda en la Etapa 7. Los tests de permisos se escribirían después del código.
  3. Adelantar la parte de Spring Security que no depende del login: reglas por ruta, `UsuarioActual` y respuestas 401/403.
- **Decisión**: opción 3.
  - `UsuarioActual` es un `record (usuarioId, perfumeriaId)` que se guarda como principal en el `SecurityContext`. Los controllers lo reciben con `@AuthenticationPrincipal`.
  - `SecurityConfig`: sin estado, sin CSRF, sin formLogin ni httpBasic. `/api/publico/**` y `/api/auth/login` abiertos, `/api/admin/**` con `ROLE_ADMIN`, cualquier otra ruta autenticada (cerrada por defecto).
  - El 401 (con `WWW-Authenticate: Bearer`) y el 403 se delegan al `HandlerExceptionResolver`, así salen como `ProblemDetail` desde `ManejadorGlobalErrores` (D-023).
  - Se excluye `UserDetailsServiceAutoConfiguration`: el usuario en memoria de Spring Boot no se usa nunca.
  - En los tests, `UsuarioDePrueba.admin(perfumeriaId)` simula lo que hará `JwtFiltro`.
- **Por qué**: los controllers se escriben una sola vez, ya con la firma definitiva, y sus permisos se prueban junto con el código. Hasta la Etapa 7 nadie puede autenticarse, así que el panel responde 401: falla cerrado, nunca abierto. La Etapa 7 solo agrega el login, `JwtFiltro` y CORS, sin tocar los controllers.

## D-025 — Paginación y orden de los listados
- **Estado**: decidida (Etapa 6)
- **Contexto**: el listado de productos del panel es paginado y ordenable, y lo mismo va a pasar con el catálogo público (Etapa 9). Hay que decidir qué parámetros acepta la API y qué JSON devuelve.
- **Alternativas**:
  1. `Pageable` de Spring Data como parámetro y `Page` como respuesta. Poco código, pero el cliente puede ordenar por cualquier propiedad (`sort=perfumeria.id`, o una que no existe y termina en 500) y pedir páginas enormes, salvo que se configuren límites aparte. El JSON de `Page` expone detalles internos y Spring Data desaconseja devolverlo así.
  2. Parámetros explícitos validados y un DTO de página propio.
- **Decisión**: opción 2.
  - Parámetros: `pagina` (desde 0, `@Min(0)`), `tamanio` (de 1 a 100, por defecto 20) y `orden`, un enum con una lista cerrada (`OrdenProducto`: `NOMBRE`, `PRECIO_ASC`, `PRECIO_DESC`, `STOCK_ASC`, `RECIENTES`). Un valor fuera de la lista responde 400.
  - Cada orden agrega el `id` como desempate, para que un producto no aparezca en dos páginas cuando hay valores repetidos.
  - Respuesta: `PaginaResponseDTO<T>` con `contenido`, `pagina`, `tamanio`, `totalElementos` y `totalPaginas`.
  - Los errores de parámetros salen con el mismo formato `errores` que los del body (D-023).
- **Por qué**: todo lo que llega del cliente queda validado y acotado, el JSON es estable, está en español (D-005) y Swagger lo documenta con nombres claros. El catálogo público va a reutilizar `PaginaResponseDTO` con su propio enum de orden.

## D-026 — Documentación de la API con Swagger
- **Estado**: decidida (Etapa 6)
- **Contexto**: la API tiene que quedar documentada para el frontend y para mostrarla en el portfolio, sin escribir la documentación a mano ni dejar que se desactualice.
- **Alternativas**:
  1. *Cómo se documentan los errores*: un `@ApiResponse` por error en cada método (decenas de anotaciones repetidas), o un `OpenApiCustomizer` que agregue los errores que se deducen de la ruta.
  2. *Dónde se sirve*: en todos los ambientes, o solo en desarrollo.
- **Decisión**:
  - springdoc genera el documento desde los controllers y los DTOs (D-012). `OpenApiConfig` agrega los datos generales y el esquema "Bearer JWT", que habilita el botón *Authorize* de Swagger UI.
  - Un `OpenApiCustomizer` decide en un solo lugar por la ruta: `/api/admin/**` lleva el candado y los errores 401 y 403; un body, un parámetro de query o un `{id}` agregan el 400; una variable en la ruta agrega el 404. Todos los errores usan el esquema `Error` (el `ProblemDetail` de D-023, con `errores`).
  - Lo que depende del negocio va con `@ApiResponse` en el controller: el 201 de las altas, el 409 de nombres repetidos o con productos, y el 404 de las relaciones de un producto (D-013). Las bajas usan `@ResponseStatus(NO_CONTENT)`, que springdoc lee como 204.
  - Swagger está apagado por defecto (`application.yml`) y el perfil `dev` lo prende: `http://localhost:8080/swagger-ui.html`. `SecurityConfig` abre sus rutas; fuera de `dev` responden 404.
- **Por qué**: el customizer hace que un controller nuevo quede documentado sin acordarse de nada, y las anotaciones quedan solo donde aportan información que no se puede deducir. Apagarlo en producción no es una barrera de seguridad (los permisos están en el backend), pero no tiene sentido publicarle a cualquiera el mapa completo del panel. Si se quiere mostrar en el portfolio con el sitio deployado, se reevalúa en la Etapa 15.

## D-027 — Cómo se implementa el login
- **Estado**: decidida (Etapa 7)
- **Contexto**: `POST /api/auth/login` tiene que verificar email y contraseña contra el hash BCrypt y devolver un JWT (D-002), sin dar pistas a quien intenta adivinar credenciales.
- **Alternativas**:
  1. `AuthenticationManager` + `UserDetailsService` + `DaoAuthenticationProvider`: la forma clásica de Spring Security. Más piezas y configuración para una sola comparación, y trae `UserDetails`, que el proyecto no usa en ningún otro lado.
  2. Un `AuthService` que busca el usuario y llama a `PasswordEncoder.matches()`.
- **Decisión**: opción 2.
  - `BCryptPasswordEncoder` con costo 10, el mismo de los hashes de la demo. No se usa `DelegatingPasswordEncoder` porque exige el prefijo `{bcrypt}` en cada hash guardado.
  - Email inexistente, contraseña incorrecta y usuario desactivado responden el mismo 401: "Email o contraseña incorrectos" (`CredencialesInvalidasException`).
  - Si el email no existe, igual se compara contra un hash de relleno, para que el tiempo de respuesta no delate qué emails están registrados. El usuario desactivado se rechaza después de comparar la contraseña, por el mismo motivo.
  - Respuesta: `{ "token": "..." }`. El panel saca el resto (nombre de la perfumería, etc.) de los endpoints del panel.
  - Limitar intentos (fuerza bruta) queda fuera del MVP: hoy hay pocos admins y BCrypt hace cada intento lento. Se reevalúa en el deploy (Etapa 15).
- **Por qué**: son unas pocas líneas que se explican de punta a punta, sin magia de configuración. Un mensaje distinto por caso le diría a un atacante qué emails existen y cuáles están activos.

## D-028 — Base del frontend: estilos, tests y lint
- **Estado**: decidida (Etapa 8)
- **Contexto**: hay que crear el proyecto de Next.js (D-001) y decidir con qué se escriben los estilos, con qué se prueba y cómo se revisa el código, sin sumar tecnologías que no hagan falta.
- **Alternativas**:
  1. *Estilos*: CSS Modules (vienen con Next) o Tailwind. Tailwind es más rápido de escribir, pero suma una tecnología y empuja hacia un aspecto de plantilla genérica, que spec.md pide evitar.
  2. *Tests*: Vitest + React Testing Library o Jest. Next tiene guía oficial para los dos; Jest necesita más configuración para entender JavaScript moderno (módulos ES, JSX).
  3. *Lint*: ESLint con `eslint-config-next`, Biome o nada.
- **Decisión**:
  - `create-next-app` 16.5 con JavaScript, App Router, carpeta `src/`, alias `@/` y la opción `--empty` (sin la plantilla de ejemplo). Sin React Compiler ni Cache Components: el MVP usa render dinámico sin caché (D-001).
  - Estilos con CSS Modules y variables CSS. El color principal de cada perfumería se aplica como variable.
  - `styles/globals.css` tiene solo las variables de diseño (colores, fuentes, escala de espacios, radio, ancho máximo), un reset mínimo, la base de los elementos HTML y dos utilidades compartidas (`.contenedor` y `.boton`). Todo lo demás va en el CSS Module de cada componente. Mobile-first: la base es para celulares y las media queries agregan para pantallas anchas.
  - Paleta neutra y cálida, con el color de la perfumería en pocos lugares (línea del encabezado, botones, foco): el protagonismo es de los productos (spec: diseño sobrio).
  - El layout de `[slug]` pone `--color-principal` y `--color-principal-texto` en el `style` de su contenedor (`utils/colores.js`). El color se vuelve a validar (`#RRGGBB`) aunque el backend ya lo valide, porque termina dentro de un atributo `style`; uno inválido usa el de la plataforma. El texto sobre el color es blanco u oscuro según el contraste WCAG, así cualquier color deja los botones legibles.
  - Fuentes con `next/font/google` (incluido en Next, no es una dependencia): Cormorant Garamond para títulos y Manrope para texto. Se descargan al hacer el build y se sirven desde el propio sitio: el navegador no llama a Google y el texto no salta al cargar. El build necesita internet.
  - Foco visible solo con teclado (`:focus-visible`), áreas táctiles de 44 px y transiciones apagadas con `prefers-reduced-motion`.
  - Tests con Vitest + React Testing Library + jsdom. Ninguna de las dos herramientas soporta Server Components `async`: se prueban los services, las utilidades y los componentes cliente; las páginas del servidor quedan para una prueba de punta a punta si hace falta más adelante.
  - Los archivos con JSX llevan extensión `.jsx` (componentes, páginas, layouts y sus tests); `.js` queda para lo que no tiene JSX (services, utilidades, configuración). Next acepta JSX en `.js`, pero Vite (el motor de Vitest) no, y habilitarlo requiere una opción interna de Vite. Con `.jsx` funciona sin configuración y se ve a simple vista qué archivo renderiza algo.
  - `vitest.config.mjs` repite el alias `@/` de `jsconfig.json` y un `vitest.setup.js` desmonta lo renderizado después de cada test. Los tests van junto al archivo que prueban (`page.test.jsx` al lado de `page.jsx`): en `app/` Next solo convierte en ruta los archivos con nombres reservados (`page`, `layout`, etc.). `npm test` corre una vez (`vitest run`) y `npm run test:watch` queda escuchando cambios.
  - ESLint con `eslint-config-next/core-web-vitals`, que avisa sobre errores de React y de performance propios de Next.
  - Dos variables para la URL de la API: `API_URL` para el servidor de Next (catálogo público) y `NEXT_PUBLIC_API_URL` para el navegador (panel). La segunda queda dentro del JavaScript que se descarga, así que nunca lleva secretos.
- **Por qué**: CSS Modules no agrega nada al proyecto y alcanza para un diseño minimalista; los estilos quedan junto a cada componente y sin choques de nombres. Vitest se configura en un archivo y corre rápido. El lint de Next es el estándar del framework y no hay que mantener reglas propias. Separar las dos URLs permite que en producción el servidor de Next llame a la API por una dirección interna mientras el navegador usa la pública.

## D-029 — Rutas del catálogo público y páginas de error
- **Estado**: decidida (Etapa 8)
- **Contexto**: cada perfumería vive en `/{slug}` (D-004). El layout, la página y los metadatos necesitan los datos de la perfumería, y hay que distinguir "no existe" de "la API no responde".
- **Alternativas**:
  1. Cada parte llama a la API por su cuenta: tres llamadas iguales por página.
  2. Una función del service envuelta en `cache()` de React, que comparte el resultado durante un mismo request.
- **Decisión**: opción 2.
  - `obtenerPerfumeriaPublica(slug)` devuelve los datos o `null` si la API responde 404. Cualquier otro error (sin conexión, 500) se propaga: no se convierte en "no existe".
  - Un texto que no tiene formato de slug (`/favicon.ico`, mayúsculas) devuelve `null` sin llamar a la API.
  - El layout y la página llaman a `notFound()` cada uno por su cuenta: Next los renderiza en paralelo, así que la verificación del layout no protege a la página.
  - `generateMetadata` devuelve `{}` cuando no hay perfumería, en vez de llamar a `notFound()`: así el HTML de la 404 trae el título "Página no encontrada". Con `notFound()` ahí, Next 16 la manda sin `<title>`.
  - El título usa un template (`%s | Nombre de la perfumería`) para que las páginas de producto y categoría (Etapa 9) solo pongan su parte.
  - `app/not-found.jsx`: 404 de todo el sitio. Next responde status 404 y agrega `noindex`. En una ruta dinámica el texto de la 404 lo dibuja el navegador (el HTML trae el status, el título y el `noindex`); es comportamiento de Next con streaming y no afecta al SEO.
  - `app/error.jsx`: errores que no son 404 (backend caído). La respuesta sale con status 500, así Google no indexa una página rota, y el botón usa `retry()`, que en Next 16 vuelve a pedir la página al servidor.
  - `/admin` es una ruta fija: gana sobre `[slug]` y lleva `robots: noindex, nofollow`.
- **Por qué**: una sola llamada a la API por página sin inventar una caché propia. Separar el 404 del error de conexión evita que una caída del backend haga que Google vea "esta perfumería no existe". El chequeo de formato ahorra llamadas inútiles a la API por pedidos automáticos del navegador.

## D-030 — Sesión del panel en el frontend
- **Estado**: decidida (Etapa 8)
- **Contexto**: el panel guarda el JWT en `localStorage` (D-002). Hay que leerlo sin romper el render del servidor (donde no existe `localStorage`), mandarlo en cada llamada y reaccionar cuando deja de servir.
- **Alternativas**:
  1. *Leer el token*: `useEffect` + `useState` al montar, o `useSyncExternalStore`. El primero muestra un render sin sesión y después otro con sesión, y el lint de React (`eslint-plugin-react-hooks` 7) marca el `setState` dentro del efecto.
  2. *Proteger las rutas*: `middleware` de Next (corre en el servidor, que no ve `localStorage`), o un layout cliente que redirige.
- **Decisión**:
  - `SesionContext` lee el token con `useSyncExternalStore`: en el servidor vale `undefined` ("todavía no se sabe"), en el navegador el valor guardado o `null`. Escucha el evento `storage`, así cerrar sesión en una pestaña la cierra en todas.
  - Expone `iniciarSesion`, `cerrarSesion` y `llamarApiConSesion`, que agrega el token a `llamarApi` (D-028) y, ante un 401 (token vencido o usuario desactivado), cierra la sesión.
  - Grupo de rutas `app/admin/(protegido)/`: su layout manda a `/admin/login` sin token y no muestra nada mientras se lee la sesión. `/admin/login` queda fuera del grupo. El grupo no aparece en la URL.
  - `app/admin/layout.jsx` provee la sesión y pone `noindex, nofollow` a todo el panel.
  - El formulario de login no valida por su cuenta: muestra el mensaje del backend (el 401 genérico de D-027 o el primer error de campo de D-023).
- **Por qué**: `useSyncExternalStore` es la forma que React ofrece para leer algo que vive fuera de React, y evita el doble render. La redirección es comodidad para el usuario: la seguridad la pone el backend, que valida el token en cada request (CLAUDE.md, multi-tenant). Cerrar la sesión ante cualquier 401 lleva al login en vez de dejar un panel que no puede cargar nada.


## D-031 — Consulta del listado público con filtros
- **Estado**: decidida (Etapa 9)
- **Contexto**: el catálogo público lista productos con filtros opcionales (búsqueda, marca, categoría, género, rango de precio) que pueden llegar en cualquier combinación. Siempre se filtra por perfumería y solo se muestran los activos (D-009).
- **Alternativas**:
  1. `@Query` con `(:marca IS NULL OR p.marca.id = :marca)` por cada filtro. Una sola consulta, pero larga y difícil de leer, y MySQL aprovecha peor los índices con esas condiciones.
  2. JPA Specifications (`JpaSpecificationExecutor`, viene con Spring Data JPA): cada filtro es una condición chica y solo se agrega al WHERE si llegó.
  3. Querydsl: consultas tipadas, pero suma una dependencia y generación de código.
- **Decisión**: opción 2.
  - `ProductoSpecifications.catalogoPublico(perfumeriaId, filtro)` arma la consulta. La perfumería y `activo = true` van siempre; el resto según `FiltroCatalogoDTO`.
  - La búsqueda es `LIKE %texto%` sobre el nombre del producto **y** el de la marca: "DIOR" encuentra los productos de Dior aunque la palabra no esté en el nombre.
  - No se pasa a minúsculas ni se sacan tildes en Java: lo resuelve la collation `utf8mb4_0900_ai_ci` (D-015). Un test contra MySQL lo comprueba.
  - `%` y `_` que escribe el usuario se escapan, con `!` como carácter de escape (la barra invertida también escapa dentro de los textos de MySQL y rompe el `ESCAPE '\'`).
  - `findAll(Specification, Pageable)` se redeclara con `@EntityGraph` para traer marca, categoría y tipo en el mismo SELECT, como el listado del panel.
  - El DTO público no expone el stock exacto ni los datos internos (`imagenId`, `activo`): solo si está disponible.
  - El listado del panel (Etapa 10) usa la misma búsqueda con `ProductoSpecifications.panel(perfumeriaId, buscar)`: la perfumería siempre, sin el filtro de activos (el admin tiene que poder encontrar un producto oculto para volver a activarlo). Reemplaza a `findByPerfumeriaId`, así los dos listados pasan por el mismo `findAll` con `@EntityGraph`.
- **Por qué**: se lee como la lista de filtros que es, cada condición se prueba por separado y no suma dependencias. `LIKE %texto%` no usa índice, pero el catálogo de una perfumería son cientos de productos ya filtrados por `perfumeria_id`; un índice FULLTEXT no busca texto parcial ("sauv") y no vale la complejidad en el MVP.

## D-032 — Búsqueda y filtros del catálogo en la URL
- **Estado**: decidida (Etapa 9)
- **Contexto**: el catálogo público tiene búsqueda, filtros y orden (D-031). Hay que decidir cómo se mandan, qué pasa con valores inválidos y cómo evitar que Google indexe miles de combinaciones del mismo catálogo (spec.md, SEO).
- **Alternativas**:
  1. Un componente cliente que arma la URL con `router.push` al cambiar cada filtro. Más interactivo, pero necesita JavaScript y suma estado en React.
  2. Un `<form method="get">` común: el navegador arma la URL y el servidor renderiza la página. Sin JavaScript, la URL se puede compartir y el botón "atrás" funciona.
- **Decisión**: opción 2.
  - Los parámetros de la URL se llaman igual que los del endpoint (`buscar`, `marca`, `categoria`, `genero`, `precioMin`, `precioMax`, `orden`) y la página va desde 1 (`?pagina=2`; la API empieza en 0).
  - `utils/filtrosCatalogo.js` se queda solo con los valores válidos. Un valor inválido (`?marca=abc`) se ignora en vez de llegar al backend, que respondería 400 y mostraría la página de error.
  - El formulario manda también los campos vacíos (`?buscar=dior&marca=&genero=`). Si llegan parámetros de filtro vacíos o inválidos, la página redirige (307) a la URL limpia. Los parámetros que no son filtros (`utm_source`, `fbclid`) no provocan la redirección. `?pagina=1` también redirige a la URL sin página.
  - Con búsqueda, filtros u otro orden: `noindex, follow`. Google no indexa las combinaciones, pero sigue los enlaces a los productos. La paginación sin filtros sí se indexa.
  - La búsqueda queda siempre a la vista; los demás filtros van en un `<details>`, abierto si hay alguno aplicado.
- **Por qué**: es el comportamiento estándar de la web, no depende de JavaScript para funcionar y deja una sola URL por combinación de filtros. Si más adelante se quiere aplicar el filtro al cambiar un select sin tocar "Aplicar", se suma un componente cliente chico encima del mismo formulario.

## D-033 — Metadatos del detalle de producto y URL pública del sitio
- **Estado**: decidida (Etapa 9)
- **Contexto**: el detalle de producto es la página que más se comparte (WhatsApp, redes) y la que Google indexa por cada perfume. El canonical y Open Graph necesitan URLs absolutas, y Next no sabe en qué dominio está publicado el sitio.
- **Alternativas**:
  1. *URL del sitio*: tomarla de los headers del request (`Host`). No necesita configuración, pero el header lo manda el cliente y detrás de un proxy puede no ser el dominio público.
  2. Variable de entorno `SITIO_URL` como `metadataBase`. Una línea más de configuración; el dominio es siempre el que se eligió.
- **Decisión**: opción 2.
  - `utils/sitio.js` lee `SITIO_URL` y falla con un mensaje claro si falta, como `API_URL`. Solo la usa el servidor (sin `NEXT_PUBLIC_`).
  - `metadataBase` va en el layout de `[slug]` y no en el raíz: solo el catálogo público la necesita, y el panel no depende de ella. Las páginas de adentro usan URLs relativas.
  - Título: marca, nombre, tipo y mililitros ("Dior Sauvage EDP 100 ml"), que distingue el frasco del decant del mismo perfume. El template del layout agrega la perfumería.
  - Descripción: siempre empieza con el producto, la perfumería y el precio, y sigue con la descripción cargada, recortada a 160 caracteres en un espacio. Así es única aunque la descripción falte o sea corta.
  - Canonical a `/{slug}/productos/{producto}` sin parámetros: un enlace con `?utm_source=...` cuenta como la misma página.
  - Open Graph `website` con título, descripción, URL, `siteName` (la perfumería) y `es_AR`. Imagen: la del producto o, si no tiene, el logo de la perfumería. Next no combina `openGraph` entre segmentos: cada página pone el suyo completo.
  - Producto inexistente, de otra perfumería o inactivo: 404 (D-009). Sin stock: 200 con "Sin stock" a la vista.
- **Por qué**: el dominio público es configuración del deploy, no algo que deba adivinarse de un header que controla el cliente. El título y la descripción repiten lo que la gente busca (marca, perfume, presentación, precio) sin depender de que la perfumería cargue textos SEO por producto.

## D-034 — Sitemap, robots.txt y canonical de los listados
- **Estado**: decidida (Etapa 9)
- **Contexto**: Google tiene que encontrar las páginas indexables de todas las perfumerías (spec.md, SEO) y solo esas. El sitemap necesita los slugs de lo que está publicado, y Next por defecto genera `sitemap.xml` y `robots.txt` una sola vez, al hacer el build.
- **Alternativas**:
  1. Armar el sitemap con los endpoints que ya existen: un listado de perfumerías nuevo y, por cada una, sus categorías y todas las páginas de productos (de a 48). Muchas llamadas, que crecen con el catálogo.
  2. Un endpoint `GET /api/publico/sitemap` con todo lo necesario en una respuesta: tres consultas en total, sin importar cuántas perfumerías haya.
  3. Un sitemap por perfumería (`generateSitemaps`) con un índice. Necesario recién cerca del límite de 50.000 URLs por archivo.
- **Decisión**: opción 2.
  - El backend devuelve, por perfumería activa, su slug, las categorías con productos activos y los productos activos con la fecha de actualización (día, sin hora: el formato pide zona horaria si lleva hora). Las URLs las arma Next, que es el que conoce sus rutas.
  - `app/sitemap.js` lista el inicio, las categorías y los productos con URLs absolutas (`SITIO_URL`, D-033). `lastModified` solo en los productos. No van la paginación ni las URLs con filtros.
  - `app/robots.js`: todo se puede rastrear menos `/admin`, y apunta al sitemap. Las URLs con filtros no se bloquean: si Google no entra, no ve su `noindex` (D-032).
  - Los dos son dinámicos (`dynamic = "force-dynamic"`): se arman en cada pedido con los datos del momento, y el build no depende de la API ni de `SITIO_URL`.
  - El inicio y las categorías sin filtros llevan canonical a su URL sin parámetros ajenos (`?utm_source=...`), con `?pagina=` si no es la primera. Con filtros, solo `noindex`: Google desaconseja mezclarlo con un canonical a otra URL.
  - La ruta fija `/api/publico/sitemap` le gana a `/api/publico/{slug}`: "sitemap" queda reservado como slug de perfumería, como "admin".
  - Una categoría sin productos activos sigue respondiendo 200 (su URL puede estar compartida, tarea 9.4), pero no va al sitemap ni al menú.
- **Por qué**: una sola llamada barata en vez de una por página del catálogo, y las URLs del sitemap son exactamente las del canonical. Con cientos de productos por perfumería el límite de 50.000 URLs queda lejos; si se acerca, se pasa a la opción 3 con el mismo endpoint.

## D-035 — Carga de datos en las pantallas del panel
- **Estado**: decidida (Etapa 10)
- **Contexto**: cada pantalla del panel (marcas, categorías, productos, configuración) pide datos a `/api/admin/**` desde el navegador con el token (D-030). Hay que mostrar carga y errores, volver a pedir después de crear o eliminar, y no mostrar una respuesta vieja que llega tarde (ej.: cambiar de página del listado rápido).
- **Alternativas**:
  1. Un `useEffect` + `useState` repetido en cada componente, como tenía `InicioPanel`. Mismo código copiado en seis pantallas, cada una con su forma de descartar respuestas viejas.
  2. Una librería de datos (TanStack Query, SWR): caché, reintentos y recarga automática. Suma una dependencia para un panel que usa una sola persona por perfumería.
  3. Un hook propio, `useDatosPanel(ruta)`, sobre `llamarApiConSesion`.
- **Decisión**: opción 3.
  - Devuelve `{ datos, error, cargando, recargar }`. `recargar()` vuelve a pedir la misma ruta (después de crear, editar o eliminar).
  - Cada pedido se identifica con la ruta y un número de versión. Una respuesta que llega cuando la ruta ya cambió o el componente se desmontó se descarta.
  - `cargando` se calcula (el último resultado guardado no es el del pedido actual) en vez de guardarse con un `setState` dentro del efecto, que el lint de React marca.
  - Mientras se recarga o se pide otra página se siguen mostrando los datos anteriores: la pantalla no parpadea.
  - El 401 no lo maneja el hook: lo resuelve la sesión, que cierra y manda al login (D-030).
  - Formularios: igual que el login, sin validación propia (`noValidate`); el backend decide y el mensaje se muestra donde corresponde. `CampoTexto` muestra el error de su campo (`errores.campo`, D-023) con `aria-invalid` y `aria-describedby`; un error que no es de un campo (409, sin conexión) va en un aviso. `maxLength` solo evita escribir de más.
  - Los formularios grandes (producto, configuración) comparten `useFormularioPanel(valoresIniciales, alGuardar)`: valores como texto, `campo(nombre)` con las props de `CampoTexto`/`CampoSelect` y su error, y `errorGeneral`. Las conversiones a lo que espera la API (números, `null`) se hacen al guardar, fuera del hook.
  - Eliminar pide confirmación con `window.confirm`: nativo, accesible y sin componente propio. Los avisos de éxito van en una región `role="status"` que siempre está en la página, así el lector de pantalla los anuncia.
  - El menú del panel (`MenuPanel`) marca la sección actual con `aria-current` (`page` en la página exacta, `true` dentro de la sección), que leen los lectores de pantalla y usa el CSS.
- **Por qué**: son treinta líneas que se leen enteras y se prueban con `renderHook`, sin dependencias nuevas. La caché y los reintentos de una librería no hacen falta: el panel siempre muestra datos frescos (D-001) y lo usa una persona a la vez. Si el panel crece mucho, el hook se puede reemplazar por una librería sin tocar las pantallas, porque devuelven lo mismo.

## D-036 — Sin consulta ni pedido por WhatsApp: el catálogo empuja a comprar
- **Estado**: decidida (Etapa 11). Reemplaza el botón "Consultar por WhatsApp" de la spec, la opción de comportamiento sin stock (D-015) y el pedido por WhatsApp desde el carrito (D-016).
- **Contexto**: la spec tenía un botón "Consultar por WhatsApp" en cada producto, con una opción por perfumería para su comportamiento sin stock, y un carrito con dos salidas: Mercado Pago o un mensaje por WhatsApp. Con pago online, cada producto quedaba con dos llamados a la acción que compiten.
- **Alternativas**:
  1. Mantener todo como estaba: consulta por producto y las dos salidas del carrito.
  2. Sacar solo la consulta por producto y dejar el pedido por WhatsApp en el carrito.
  3. Sacar los dos: el catálogo solo tiene "Comprar" y "Agregar al carrito", y se paga con Mercado Pago.
- **Decisión**: opción 3.
  - Cada producto muestra "Comprar" (agrega y va directo al checkout) y "Agregar al carrito" (agrega y deja seguir mirando). Se construyen en la Etapa 12.
  - Se quita `comportamiento_sin_stock` con una migración nueva (`V2__quita_comportamiento_sin_stock.sql`), no editando la V1 (D-019): también sale del enum, la entidad, los DTOs y la pantalla de configuración. Un producto sin stock muestra "Sin stock" y no se puede comprar.
  - El número de WhatsApp de la perfumería se queda: lo usa "Coordinar entrega por WhatsApp" después de pagar (el envío se coordina por fuera del sitio, D-016).
  - Si la perfumería no tiene Mercado Pago configurado y activo, el catálogo no muestra los botones de compra y funciona como vitrina.
- **Por qué**: un solo camino de compra es más claro para el comprador y deja cada venta registrada como pedido, con su stock descontado. Una opción del panel que ya no decide nada confunde al admin, así que se borra en vez de dejarla sin uso. La consulta y el pedido por WhatsApp se pueden volver a sumar más adelante si algún cliente los pide (ver "Segunda versión" en roadmap.md).

## D-037 — Imágenes del catálogo: `<img>` con transformaciones de Cloudinary
- **Estado**: decidida (Etapa 11)
- **Contexto**: la API devuelve la URL de la imagen original (D-003). El catálogo tiene que mostrarla cuadrada, liviana y del tamaño justo para cada pantalla, sin saltos en la grilla mientras carga.
- **Alternativas**:
  1. `next/image`: optimiza en el servidor de Next (achica y convierte a WEBP/AVIF). Exige declarar los dominios permitidos y repite el trabajo que Cloudinary ya hace, con un servidor más en el medio.
  2. `next/image` con un `loader` de Cloudinary: deja el trabajo en Cloudinary, pero suma configuración para lo mismo que hace un `srcSet` escrito a mano.
  3. `<img>` común con la transformación en la URL y `srcSet`.
- **Decisión**: opción 3.
  - `utils/imagenes.js` inserta la transformación después de `/image/upload/`. Una URL que no es de Cloudinary se usa tal cual.
  - Fotos de producto: `c_fill,g_auto,ar_1:1,f_auto,q_auto` con varios anchos en `srcSet` y un `sizes` que sigue a la grilla (2, 3 o 4 columnas). `g_auto` recorta alrededor de lo importante de la foto, no del centro.
  - `FotoProducto` es el único componente con la foto: diferida (`loading="lazy"`) en la grilla, prioritaria (`eager` + `fetchPriority="high"`) en el detalle, donde es lo más grande de la página (LCP). Sin foto muestra el recuadro con la marca en el mismo lugar.
  - Texto alternativo: el nombre completo en el detalle; vacío en la tarjeta y en el logo, porque el nombre ya está escrito al lado y el lector de pantalla lo leería dos veces.
  - Logo del encabezado: `c_fit` (sin recortar) a 40 px de alto, pidiendo el doble para pantallas de alta densidad. Va junto al nombre, no en su lugar: hay logos que son solo un símbolo.
  - Open Graph: 1200 × 630 en JPG con `c_pad` sobre blanco, el tamaño que muestran WhatsApp y las redes; algunos de esos servicios no leen WEBP ni AVIF.
  - La regla de lint `@next/next/no-img-element` se desactiva línea por línea, con el motivo, solo en esos dos `<img>`.
- **Por qué**: Cloudinary ya resuelve recorte, tamaño, formato y CDN desde la URL; pasar además por el optimizador de Next sería hacerlo dos veces. Un `srcSet` explícito se lee y se prueba sin configuración.

## D-038 — Integración con Mercado Pago: token por llamada, preferencia aparte y respuestas del webhook
- **Estado**: decidida (Etapa 13)
- **Contexto**: D-016 a D-018 definen qué hace el pago; faltaba decidir cómo se integra el SDK con varias perfumerías, en qué momento se crea la preferencia, qué responde el webhook en cada caso y cómo se prueba sin URL pública.
- **Alternativas**:
  1. *Token*: configurarlo en el SDK de forma global (`MercadoPagoConfig.setAccessToken`) antes de cada llamada, o pasarlo en cada llamada con `MPRequestOptions`. La global es estática: dos pedidos de perfumerías distintas al mismo tiempo pueden pisarse y cobrar o consultar con la cuenta equivocada.
  2. *Preferencia*: crearla al crear el pedido, en el mismo request, o en un endpoint aparte. En el mismo request, si Mercado Pago falla, el pedido se crea sin forma de pagarlo, o se pierde si se deshace la transacción; además, la conexión a la base queda tomada mientras se espera a Mercado Pago.
  3. *Webhook real en desarrollo*: un túnel (cloudflared o ngrok) para recibir notificaciones en local, o cubrir el webhook con tests y probarlo de verdad con el backend deployado.
- **Decisión**:
  - El SDK queda detrás de una clase propia y el token de la perfumería se pasa en cada llamada. Nunca se usa la configuración global del SDK. Los services se prueban con Mockito y ningún test llama a Mercado Pago.
  - La preferencia se crea en un endpoint aparte, `POST /api/publico/{slug}/pedidos/{codigo}/pago`, que devuelve la URL de Checkout Pro. Solo para pedidos `PENDIENTE_PAGO`; si el pedido ya tiene preferencia, se reutiliza. El frontend crea el pedido, pide el pago y redirige; si falla, el pedido sigue en pie y se puede pagar desde su página.
  - Respuestas del webhook:
    - firma inválida o ausente → 401, no se procesa;
    - pedido que no existe en esa perfumería, perfumería sin credenciales, aviso que no es de un pago (`type` distinto de `payment`) o pago que no existe en la cuenta de esa perfumería (Mercado Pago responde 404) → 200 sin procesar y un registro en el log: reintentar no lo va a arreglar;
    - un `status` de pago que no conocemos → 500, para que Mercado Pago reintente en lugar de guardar un estado inventado;
    - error al consultar el pago a Mercado Pago → 5xx, para que Mercado Pago reintente.
  - Variables de entorno nuevas: la clave de cifrado de las credenciales (D-018), la URL pública del backend (`notification_url`) y la URL del sitio (URLs de retorno). Los tests usan valores fijos de application-test.yml.
  - Sin túnel: en la Etapa 13 se prueban la preferencia y el pago en modo prueba, y el webhook con tests. El webhook real se prueba en la Etapa 15, con el backend deployado.
- **Por qué**: con varias perfumerías, el token global es un error de concurrencia esperando a pasar, y uno grave: plata en la cuenta equivocada. Separar la preferencia deja el pedido a salvo de una falla de Mercado Pago y no bloquea la base durante una llamada externa. Responder 200 cuando reintentar no sirve evita que Mercado Pago insista días, y responder 5xx cuando sí sirve aprovecha sus reintentos. El túnel sería una herramienta más para algo que el deploy resuelve dos etapas después.

## D-039 — Validación de la firma del webhook con el SDK, sin tolerancia de tiempo
- **Estado**: decidida (Etapa 13). Se verifica con un aviso real en la Etapa 15
- **Contexto**: cada aviso de Mercado Pago trae `x-signature` (`ts=…,v1=<hash>`) y `x-request-id`. El hash es HMAC-SHA256, con el secreto del webhook de la perfumería, de `id:{data.id};request-id:{x-request-id};ts:{ts};`. Hay que validarlo antes de procesar nada (D-016, D-038).
- **Alternativas**:
  1. Escribirla con `javax.crypto`: unas 30 líneas (parsear el header, armar el texto, HMAC, comparar). Todo a la vista, pero si Mercado Pago cambia el formato lo mantenemos nosotros.
  2. `WebhookSignatureValidator` del SDK 3.x (D-012): parsea el header (también versiones futuras como `v2`), compara en tiempo constante y opcionalmente rechaza avisos viejos según `ts`.
- **Decisión**: opción 2, detrás de `ValidadorFirmaWebhook`, la única clase que lo conoce (igual que `ClienteMercadoPago`). Una firma ausente, mal formada o que no coincide lanza `FirmaWebhookInvalidaException`, que responde 401; el motivo va al log, no a la respuesta. Sin tolerancia de tiempo: el SDK toma `ts` como segundos y eso no está confirmado contra un aviso real; si llegara en milisegundos, se rechazarían todos. Los tests calculan las firmas a mano con la fórmula documentada, así también comprueban al SDK.
- **Por qué**: es criptografía que mantiene quien define el formato, y no suma dependencias. La tolerancia de tiempo protege contra reenviar un aviso viejo, y acá reenviarlo no hace daño: el webhook consulta el pago a la API de Mercado Pago (nunca usa el body) y es idempotente. Si en la Etapa 15 se confirma que `ts` llega en segundos, se puede activar.
