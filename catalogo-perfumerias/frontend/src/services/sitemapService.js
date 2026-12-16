import { llamarApi } from "./api";

// Datos del sitemap (D-034): por cada perfumería activa, su slug, los slugs de sus categorías con productos
// y sus productos activos con la fecha de actualización: [{ slug, categorias: [...], productos: [{ slug, actualizado }] }].
export function obtenerDatosSitemap() {
  return llamarApi("/api/publico/sitemap");
}
