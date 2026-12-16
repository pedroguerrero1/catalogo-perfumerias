// URL pública del catálogo (ej.: https://catalogo.com), desde la variable de entorno SITIO_URL.
// Hace falta para todo lo que tiene que ir con URL absoluta: canonical, Open Graph y sitemap (D-033).
// Solo la lee el servidor de Next; no lleva NEXT_PUBLIC_ porque el navegador no la necesita.
export function urlDelSitio() {
  const url = process.env.SITIO_URL;
  if (!url) {
    throw new Error("Falta la variable de entorno SITIO_URL (ver frontend/.env.example).");
  }
  return new URL(url);
}
