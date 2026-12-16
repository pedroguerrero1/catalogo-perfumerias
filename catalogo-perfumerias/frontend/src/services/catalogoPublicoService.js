import { cache } from "react";
import { esSlugValido } from "@/utils/slug";
import { ErrorApi, llamarApi } from "./api";

// Categorías y marcas del catálogo público (tarea 9.4): menú, opciones de los filtros y página de categoría.
// El backend devuelve solo las que tienen algún producto activo, ordenadas por nombre.

// cache(): el layout (menú) y la página (filtros) la piden en el mismo request; así se llama una sola vez.
export const listarCategorias = cache((slug) => llamarApi(`/api/publico/${slug}/categorias`));

export function listarMarcas(slug) {
  return llamarApi(`/api/publico/${slug}/marcas`);
}

// Una categoría por slug, o null si no existe en esa perfumería (mismo criterio que obtenerPerfumeriaPublica).
// cache(): la usan generateMetadata y la página en el mismo request.
export const obtenerCategoriaPublica = cache(async (slug, slugCategoria) => {
  if (!esSlugValido(slugCategoria)) {
    return null;
  }
  try {
    return await llamarApi(`/api/publico/${slug}/categorias/${slugCategoria}`);
  } catch (error) {
    if (error instanceof ErrorApi && error.status === 404) {
      return null;
    }
    // Backend caído o error 500: no es "no existe". Lo muestra app/error.jsx.
    throw error;
  }
});
