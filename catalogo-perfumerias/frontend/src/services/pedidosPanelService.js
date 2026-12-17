// Pedidos del panel. llamar es llamarApiConSesion de SesionContext (D-030):
// lleva el token, y la perfumería la toma el backend del token, nunca de la llamada.

const RUTA = "/api/admin/pedidos";
export const TAMANIO_PAGINA_PEDIDOS = 20;

// Ruta del listado para useDatosPanel (D-035). pagina empieza en 1 (la de la URL); la API cuenta desde 0 (D-025).
// estado es opcional: vacío lista todos. El orden lo fija el backend (los más nuevos primero).
export function rutaListadoPedidos(pagina, estado = "") {
  const query = new URLSearchParams({ pagina: String(pagina - 1), tamanio: String(TAMANIO_PAGINA_PEDIDOS) });
  if (estado) {
    query.set("estado", estado);
  }
  return `${RUTA}?${query}`;
}

export function rutaPedido(id) {
  return `${RUTA}/${id}`;
}

// Devuelve el pedido actualizado. Si el cambio no está permitido desde el estado actual, el backend
// responde 409 con el motivo: es la regla que vale, los botones del panel solo la reflejan.
export function cambiarEstadoPedido(llamar, id, estado) {
  return llamar(`${RUTA}/${id}/estado`, { metodo: "PATCH", cuerpo: { estado } });
}
