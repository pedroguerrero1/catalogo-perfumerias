// Altas, cambios y bajas de los recursos simples del panel (marcas, tipos de producto, categorías).
// Todos siguen la misma forma REST: POST a la ruta base, PUT y DELETE a ruta/{id}.
// El listado se pide con useDatosPanel (D-035).
//
// llamar es llamarApiConSesion de SesionContext: lleva el token y cierra la sesión ante un 401 (D-030).
// La perfumería nunca viaja en la llamada: el backend la toma del token.

export const RUTAS_PANEL = {
  marcas: "/api/admin/marcas",
  tiposProducto: "/api/admin/tipos-producto",
  categorias: "/api/admin/categorias",
};

export function crearRecurso(llamar, rutaBase, datos) {
  return llamar(rutaBase, { metodo: "POST", cuerpo: datos });
}

export function actualizarRecurso(llamar, rutaBase, id, datos) {
  return llamar(`${rutaBase}/${id}`, { metodo: "PUT", cuerpo: datos });
}

export function eliminarRecurso(llamar, rutaBase, id) {
  return llamar(`${rutaBase}/${id}`, { metodo: "DELETE" });
}
