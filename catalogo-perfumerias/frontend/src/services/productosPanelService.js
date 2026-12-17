// Productos del panel. llamar es llamarApiConSesion de SesionContext (D-030):
// lleva el token, y la perfumería la toma el backend del token, nunca de la llamada.

const RUTA = "/api/admin/productos";
export const TAMANIO_PAGINA_PANEL = 20;

// Ruta del listado para useDatosPanel (D-035). pagina empieza en 1 (la de la URL); la API cuenta desde 0 (D-025).
// buscar es opcional: vacío no se manda.
export function rutaListadoProductos(pagina, orden, buscar = "") {
  const query = new URLSearchParams({ pagina: String(pagina - 1), tamanio: String(TAMANIO_PAGINA_PANEL), orden });
  if (buscar) {
    query.set("buscar", buscar);
  }
  return `${RUTA}?${query}`;
}

// Cambios rápidos desde la grilla: cada uno manda un solo dato y devuelve el producto actualizado.
export function cambiarStock(llamar, id, stock) {
  return llamar(`${RUTA}/${id}/stock`, { metodo: "PATCH", cuerpo: { stock } });
}

export function cambiarPrecio(llamar, id, precio) {
  return llamar(`${RUTA}/${id}/precio`, { metodo: "PATCH", cuerpo: { precio } });
}

export function cambiarActivo(llamar, id, activo) {
  return llamar(`${RUTA}/${id}/activo`, { metodo: "PATCH", cuerpo: { activo } });
}
