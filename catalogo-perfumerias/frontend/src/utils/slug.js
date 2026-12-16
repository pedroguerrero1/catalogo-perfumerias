// Formato de los slugs que genera el backend (D-014): minúsculas, números y guiones internos.
const FORMATO_SLUG = /^[a-z0-9]+(-[a-z0-9]+)*$/;

// Una URL que no puede ser un slug (ej.: /favicon.ico, mayúsculas) no llega a la API.
export function esSlugValido(texto) {
  return FORMATO_SLUG.test(texto);
}
