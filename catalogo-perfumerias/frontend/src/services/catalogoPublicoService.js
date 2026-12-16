import { llamarApi } from "./api";

// Categorías y marcas del catálogo público (tarea 9.4): opciones de los filtros y menú.
// El backend devuelve solo las que tienen algún producto activo, ordenadas por nombre.

export function listarCategorias(slug) {
  return llamarApi(`/api/publico/${slug}/categorias`);
}

export function listarMarcas(slug) {
  return llamarApi(`/api/publico/${slug}/marcas`);
}
