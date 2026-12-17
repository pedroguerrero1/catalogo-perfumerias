import { llamarApi, llamarApiSiExiste } from "./api";

// Pedidos del catálogo público (D-016): crear el pedido desde el carrito y verlo por su código.

// Confirma el carrito. Solo viajan productoId y cantidad: precios, total y stock los pone el backend
// desde la base (regla de pagos en CLAUDE.md). Devuelve el pedido creado, con su código.
// Corre en el navegador (formulario del carrito). Los errores llegan como ErrorApi: 400 con errores por campo,
// 404 si un producto ya no está a la venta, 409 si no alcanza el stock.
export function crearPedido(slug, comprador, items) {
  return llamarApi(`/api/publico/${slug}/pedidos`, {
    metodo: "POST",
    cuerpo: {
      ...comprador,
      items: items.map(({ productoId, cantidad }) => ({ productoId, cantidad })),
    },
  });
}

// El código lo genera el backend: 10 letras y números. Uno con otra forma no llega a la API.
const FORMATO_CODIGO = /^[A-Za-z0-9]{10}$/;

// El pedido por código, o null si no existe en esa perfumería (el backend responde 404, D-013).
// Sin cache(): el estado cambia (vence, se paga) y la página tiene que mostrar el actual.
export async function obtenerPedidoPublico(slug, codigo) {
  if (!FORMATO_CODIGO.test(codigo)) {
    return null;
  }
  return llamarApiSiExiste(`/api/publico/${slug}/pedidos/${codigo}`);
}
