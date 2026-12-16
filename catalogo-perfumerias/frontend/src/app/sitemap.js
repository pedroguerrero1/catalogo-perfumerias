import { obtenerDatosSitemap } from "@/services/sitemapService";
import { urlDelSitio } from "@/utils/sitio";

// Por defecto Next genera el sitemap una vez, al hacer el build. Así quedaría con los productos de ese
// momento: dinámico, se arma con los datos de la API en cada pedido (D-034).
export const dynamic = "force-dynamic";

// /sitemap.xml con las páginas indexables de todas las perfumerías (D-034): el inicio, las categorías con
// productos y los productos activos. Nada con filtros ni búsquedas (noindex, D-032) ni la paginación,
// que Google encuentra siguiendo los enlaces. Las URLs son las mismas que el canonical de cada página.
// lastModified solo en los productos: es la única fecha que dice cuándo cambió lo que muestra la página.
export default async function sitemap() {
  const sitio = urlDelSitio();
  const url = (ruta) => new URL(ruta, sitio).href;
  const perfumerias = await obtenerDatosSitemap();

  return perfumerias.flatMap(({ slug, categorias, productos }) => [
    { url: url(`/${slug}`) },
    ...categorias.map((categoria) => ({ url: url(`/${slug}/categorias/${categoria}`) })),
    ...productos.map((producto) => ({
      url: url(`/${slug}/productos/${producto.slug}`),
      lastModified: producto.actualizado,
    })),
  ]);
}
