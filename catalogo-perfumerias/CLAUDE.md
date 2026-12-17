# Catálogo de Perfumerías

Plataforma de catálogos digitales para perfumerías: catálogo público + panel administrativo, preparada para múltiples perfumerías (multi-tenant).
Es un producto reutilizable para clientes reales y el proyecto principal de mi portfolio: tengo que poder explicar y defender cada decisión y cada archivo.

## Stack
- Backend: Java 25, Spring Boot 4.1, Spring Web, Spring Data JPA (Hibernate), Bean Validation, Spring Security, Maven
- Base de datos: MySQL 8.4, migraciones con Flyway (D-019)
- Frontend: Next.js (App Router) + JavaScript (D-001)
- Autenticación: JWT con jjwt y filtro propio (D-002)
- Imágenes: Cloudinary (D-003)
- Pagos: Mercado Pago Checkout Pro con el SDK oficial de Java (D-016, D-018)
- Documentación de API: Swagger / OpenAPI (springdoc)

## Idioma (D-005)
Todo en español: explicaciones, docs, commits y código (clases, métodos, variables, tablas, columnas, endpoints).
En inglés solo lo propio del framework y las convenciones de Java/Spring: sufijos de capa (ProductoController, ProductoService, ProductoRepository, ProductoDTO), prefijos get/set/is y métodos heredados o derivados (findById, save, findByPerfumeriaId).
Ejemplos: entidad Producto, tabla productos, columna perfumeria_id, endpoint /api/productos, método buscarPorCategoria(), commit "feat: agrega entidad Producto".

## Documentación del proyecto
Antes de proponer cambios, leé los documentos que apliquen a la tarea:
- docs/spec.md — qué tiene que hacer el producto (requisitos)
- docs/roadmap.md — etapas y en qué etapa estamos
- docs/decisiones.md — decisiones técnicas tomadas y su porqué
- docs/modelo-datos.md — modelo de datos (se crea en la etapa 3)

## Arquitectura backend
Paquetes por responsabilidad: controller, service, repository, entity, dto, mapper, exception, security, config.
No crear paquetes ni capas que no tengan una responsabilidad real.

- Controller: recibe la petición HTTP, valida con @Valid, delega al service y devuelve el status code correcto. Sin lógica de negocio.
- Service: lógica de negocio, transacciones y aislamiento por perfumería.
- Repository: acceso a datos. Las consultas de datos de una perfumería siempre filtran por perfumeria_id.
- Las entidades JPA nunca se devuelven desde la API: se usan DTOs de request y de response.
- Errores: excepciones propias + @RestControllerAdvice con un formato de error uniforme.

## Multi-tenant (regla crítica)
- Toda entidad que pertenece a una perfumería tiene perfumeria_id.
- En el panel admin, la perfumería sale del usuario autenticado. NUNCA de un parámetro, header o body enviado por el cliente.
- Pedir un recurso de otra perfumería responde 404 (no revelar que existe).
- Cada service que maneja datos de una perfumería tiene tests que verifican el aislamiento entre perfumerías.
- El aislamiento se garantiza en el backend. El frontend nunca es la barrera de seguridad.

## Pagos (regla crítica)
- El precio y el total se calculan en el backend desde la base. Nunca se confía en el precio que manda el frontend.
- El access token de Mercado Pago vive solo en el backend (variable de entorno o configuración cifrada). Nunca en Next.
- Un pedido se marca como pagado SOLO cuando lo confirma el webhook de Mercado Pago, consultando el pago a su API. La página de "pago exitoso" no confirma nada.
- El webhook es idempotente: si llega dos veces, el pedido no se procesa dos veces.
- Usamos Checkout Pro: el cliente paga en Mercado Pago, nunca manejamos datos de tarjeta.

## Arquitectura frontend
src/: app (rutas de Next.js, equivale a pages), components, services (llamadas a la API), hooks, context, utils, styles.
Catálogo público con componentes de servidor (SEO); panel admin con componentes cliente.
Componentes chicos y con una responsabilidad. Nada hardcodeado: productos, WhatsApp y configuración vienen de la API.

## Prohibido
- Secrets o credenciales en el código o en Git (usar variables de entorno; .env en .gitignore)
- Contraseñas sin hash (usar BCrypt)
- Agregar dependencias, librerías o tecnologías sin preguntarme antes
- Microservicios, patrones o capas que no resuelvan un problema real de este proyecto
- Lógica de negocio en controllers o en React
- Archivos o componentes gigantes
- Firebase como base de datos principal

## Cómo trabajar conmigo
Soy desarrollador junior/intermedio y estoy aprendiendo. Actuá como desarrollador senior y mentor, no como alguien que hace todo por mí.

1. Antes de editar: explicá en pocas líneas qué vas a hacer y qué archivos vas a crear o modificar.
2. Tareas chicas: una tarea = un cambio que pueda revisar = un commit.
3. Después de editar: explicá las partes importantes, cómo probarlo y, si había una alternativa, cuál era y por qué no la elegiste.
4. Si lo que pido es demasiado complejo para la etapa actual, decímelo y proponé algo más simple.
5. Explicaciones prácticas y breves, no académicas.
6. No avances a la siguiente tarea sin mi aprobación.
7. Cuando tomemos una decisión técnica, proponé la entrada para docs/decisiones.md.
8. Al terminar una tarea, actualizá el estado en docs/roadmap.md.

## Git
- Una rama por funcionalidad (ej: feat/productos-crud).
- Commits chicos con prefijo: feat:, fix:, refactor:, docs:, test:, chore:
- Proponé el mensaje de commit; el commit lo hago yo después de revisar el diff.

## Testing
- Cada service nuevo se escribe junto con sus tests unitarios (JUnit 5 + Mockito).
- Controllers: @WebMvcTest para validaciones, status codes y permisos.
- Probar lógica de negocio, validaciones, permisos y aislamiento entre perfumerías. No probar getters/setters ni código trivial.

## Comandos
- MySQL local: servicio `MySQL84`, arranca solo con Windows (`Start-Service MySQL84` necesita PowerShell como administrador); preparación inicial en docs/mysql-local.md
- Backend (desde backend/) necesita DB_URL, DB_USUARIO, DB_CONTRASENA, JWT_SECRETO, CLOUDINARY_URL y CREDENCIALES_CLAVE (variables de entorno o backend/.env). Los tests no necesitan JWT_SECRETO, CLOUDINARY_URL ni CREDENCIALES_CLAVE: usan valores fijos de application-test.yml y nunca llaman a Cloudinary. En producción también CORS_ORIGENES, API_URL_PUBLICA y SITIO_URL (en dev el perfil ya pone las de localhost)
- Levantar en desarrollo local, siempre con el perfil dev (D-020): ./mvnw spring-boot:run "-Dspring-boot.run.profiles=dev" — carga los datos de demo: admins admin@lumiere.test y admin@ambar.test, contraseña demo1234
  - Sin el perfil falla con "Detected applied migration not resolved locally: datos demo": la base local ya tiene la demo aplicada y sin dev Flyway no ve db/demo. No se arregla ignorando migraciones faltantes en la configuración, porque ese chequeo protege a producción.
- Swagger UI (solo con el perfil dev, D-026): http://localhost:8080/swagger-ui.html
- Tests: ./mvnw test — usan el perfil test y la base catalogo_test
- Frontend (desde frontend/): copiar .env.example como .env.local (API_URL y NEXT_PUBLIC_API_URL), después npm run dev (http://localhost:3000) | npm run lint | npm test (Vitest, una pasada) | npm run test:watch
