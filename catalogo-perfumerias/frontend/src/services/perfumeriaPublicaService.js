import { cache } from "react";
import { ErrorApi, llamarApi } from "./api";

// Formato de los slugs que genera el backend (D-014): minúsculas, números y guiones internos.
const FORMATO_SLUG = /^[a-z0-9]+(-[a-z0-9]+)*$/;

// Datos públicos de una perfumería, o null si no existe (o está inactiva: el backend responde el mismo 404).
// cache() hace que el layout, la página y generateMetadata compartan una sola llamada por request.
export const obtenerPerfumeriaPublica = cache(async (slug) => {
  // Una URL que no puede ser un slug (ej.: /favicon.ico) no llega a la API.
  if (!FORMATO_SLUG.test(slug)) {
    return null;
  }
  try {
    return await llamarApi(`/api/publico/${slug}`);
  } catch (error) {
    if (error instanceof ErrorApi && error.status === 404) {
      return null;
    }
    // Backend caído o error 500: no es "no existe". Lo muestra app/error.jsx.
    throw error;
  }
});
