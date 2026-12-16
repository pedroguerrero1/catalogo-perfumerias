import { cache } from "react";
import { esSlugValido } from "@/utils/slug";
import { llamarApiSiExiste } from "./api";

// Datos públicos de una perfumería, o null si no existe (o está inactiva: el backend responde el mismo 404).
// cache() hace que el layout, la página y generateMetadata compartan una sola llamada por request.
export const obtenerPerfumeriaPublica = cache(async (slug) => {
  // Una URL que no puede ser un slug (ej.: /favicon.ico) no llega a la API.
  if (!esSlugValido(slug)) {
    return null;
  }
  return llamarApiSiExiste(`/api/publico/${slug}`);
});
