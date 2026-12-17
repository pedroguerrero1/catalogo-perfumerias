// Estados del pedido (docs/modelo-datos.md, "Estados del pedido") y textos para mostrarlos.
// nombre: la etiqueta corta (página del pedido y panel). paraComprador: qué significa para quien compró.
export const ESTADOS_PEDIDO = {
  PENDIENTE_PAGO: { nombre: "Pendiente de pago", paraComprador: "Todavía no registramos el pago." },
  PAGADO: { nombre: "Pagado", paraComprador: "Recibimos tu pago. Escribinos para coordinar la entrega." },
  REQUIERE_REVISION: {
    nombre: "En revisión",
    paraComprador: "Recibimos tu pago y estamos revisando el pedido. Escribinos y lo resolvemos juntos.",
  },
  ENTREGADO: { nombre: "Entregado", paraComprador: "El pedido ya fue entregado. ¡Gracias por tu compra!" },
  VENCIDO: {
    nombre: "Vencido",
    paraComprador: "No se registró el pago a tiempo. Si todavía lo querés, podés hacer el pedido de nuevo.",
  },
  CANCELADO: { nombre: "Cancelado", paraComprador: "El pedido fue cancelado." },
  REEMBOLSADO: { nombre: "Reembolsado", paraComprador: "Se devolvió el pago del pedido." },
};

export const ENTREGAS = {
  RETIRO: "Retiro en el local",
  ENVIO: "Envío a domicilio",
};

// Con el pago confirmado, la entrega se coordina por WhatsApp (D-016, D-036).
const ESTADOS_PARA_COORDINAR = ["PAGADO", "REQUIERE_REVISION"];

// Enlace "Coordinar entrega por WhatsApp" con el código del pedido ya escrito, o null si no corresponde:
// el pedido no está pagado, o la perfumería no cargó su WhatsApp. El número sale de la configuración
// de la perfumería (solo dígitos con código de país), nunca escrito en el frontend.
export function enlaceCoordinarEntrega(pedido, whatsapp) {
  if (!whatsapp || !ESTADOS_PARA_COORDINAR.includes(pedido.estado)) {
    return null;
  }
  const mensaje = `Hola! Quiero coordinar la entrega del pedido ${pedido.codigo}.`;
  return `https://wa.me/${whatsapp}?text=${encodeURIComponent(mensaje)}`;
}

// "2026-12-17T17:15:37.871" → "17:15". La API manda fecha y hora sin zona, en la hora de la perfumería:
// se toma tal cual del texto, porque new Date() la reinterpretaría en la zona de quien ejecuta el código.
export function horaDe(fechaHora) {
  return fechaHora?.slice(11, 16) ?? "";
}
