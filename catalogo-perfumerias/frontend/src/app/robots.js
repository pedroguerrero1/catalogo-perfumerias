import { urlDelSitio } from "@/utils/sitio";

// Dinámico como el sitemap: SITIO_URL se lee al responder y no hace falta tenerla al hacer el build.
export const dynamic = "force-dynamic";

// /robots.txt (D-034): todo el catálogo se puede rastrear, menos el panel. Las URLs con filtros no se
// bloquean acá: si Google no puede entrar, no ve su noindex (D-032) y podría indexarlas igual por los enlaces.
export default function robots() {
  return {
    rules: { userAgent: "*", allow: "/", disallow: "/admin" },
    sitemap: new URL("/sitemap.xml", urlDelSitio()).href,
  };
}
