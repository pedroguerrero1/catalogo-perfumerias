import { cache } from "react";
import { esSlugValido } from "@/utils/slug";
import { ErrorApi, llamarApi } from "./api";

// Productos del catálogo público (D-031). Devuelve la página tal cual la arma el backend (D-025):
// { contenido, pagina, tamanio, totalElementos, totalPaginas }.
// parametros: los del endpoint (pagina desde 0, tamanio, orden, buscar, marca, categoria, genero,
// precioMin, precioMax). Los vacíos no se mandan: un "?marca=" vacío no es "sin filtro" para Spring.
// Sin try/catch: si la perfumería no existe, la página ya respondió 404 antes de llamar acá,
// y cualquier otro error lo muestra app/error.jsx.
export async function listarProductos(slug, parametros = {}) {
  const query = new URLSearchParams();
  for (const [nombre, valor] of Object.entries(parametros)) {
    if (valor !== undefined && valor !== null && valor !== "") {
      query.set(nombre, String(valor));
    }
  }
  const texto = query.toString();
  return llamarApi(`/api/publico/${slug}/productos${texto ? `?${texto}` : ""}`);
}

// Un producto por slug, o null si no existe en esa perfumería o está inactivo: el backend responde
// el mismo 404 y no revela que existe (D-009). Mismo criterio que obtenerPerfumeriaPublica.
// cache(): la usan generateMetadata y la página en el mismo request.
export const obtenerProductoPublico = cache(async (slug, slugProducto) => {
  if (!esSlugValido(slugProducto)) {
    return null;
  }
  try {
    return await llamarApi(`/api/publico/${slug}/productos/${slugProducto}`);
  } catch (error) {
    if (error instanceof ErrorApi && error.status === 404) {
      return null;
    }
    // Backend caído o error 500: no es "no existe". Lo muestra app/error.jsx.
    throw error;
  }
});
