# Frontend — Catálogo de Perfumerías

Next.js (App Router) con JavaScript (D-001): catálogo público con Server Components (SEO) y panel admin con componentes cliente.
Next no tiene lógica de negocio: muestra datos de la API de Spring y arma URLs.

## Comandos (desde frontend/)
- `npm install` — instala las dependencias
- `npm run dev` — servidor de desarrollo en http://localhost:3000 (el backend tiene que estar levantado con el perfil dev)
- `npm run build` — build de producción
- `npm run lint` — ESLint
- `npm test` — tests con Vitest (una pasada); `npm run test:watch` los vuelve a correr al guardar

## Variables de entorno
Copiar `.env.example` como `.env.local`. Ver los comentarios de cada variable.

## Estructura de src/
- `app/` — rutas de Next.js (cada carpeta es una URL)
- `components/` — componentes de React chicos y con una responsabilidad
- `services/` — llamadas a la API
- `hooks/` — hooks propios
- `context/` — contextos de React (ej.: sesión del panel)
- `utils/` — funciones puras (formatos, armado de URLs)
- `styles/` — estilos globales y variables CSS

Los archivos con JSX usan `.jsx`; el resto, `.js` (D-028). Cada test va al lado del archivo que prueba: `page.test.jsx` junto a `page.jsx`.

Las carpetas se crean cuando una tarea las necesita: Git no guarda carpetas vacías.
