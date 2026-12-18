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

// Estados de un pago de Mercado Pago (EstadoPago en el backend), para el detalle del pedido en el panel.
export const ESTADOS_PAGO = {
  PENDIENTE: "Pendiente",
  EN_PROCESO: "En proceso",
  APROBADO: "Aprobado",
  RECHAZADO: "Rechazado",
  CANCELADO: "Cancelado",
  REEMBOLSADO: "Reembolsado",
  CONTRACARGO: "Contracargo",
  EN_MEDIACION: "En mediación",
};

// Lo que el webhook registra pero no resuelve solo (RegistroPagoService), para avisarle al admin en el detalle.
// null si no hay nada que revisar.
export function avisoDePagos(pedido) {
  const pagos = pedido.pagos ?? [];
  const aprobados = pagos.filter((pago) => pago.estado === "APROBADO").length;
  if (aprobados > 1) {
    return `Este pedido tiene ${aprobados} pagos aprobados: revisá en Mercado Pago si hay que reembolsar alguno.`;
  }
  const devuelto = pagos.some((pago) => pago.estado === "CONTRACARGO" || pago.estado === "REEMBOLSADO");
  if (devuelto && pedido.estado === "ENTREGADO") {
    return "Se devolvió un pago de este pedido ya entregado: revisalo en Mercado Pago.";
  }
  return null;
}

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

// "2026-12-17T17:15:37.871" → "17/12/2026 17:15", por el mismo motivo que horaDe.
export function fechaHoraDe(fechaHora) {
  if (!fechaHora) {
    return "";
  }
  const [anio, mes, dia] = fechaHora.slice(0, 10).split("-");
  return `${dia}/${mes}/${anio} ${horaDe(fechaHora)}`;
}

// ?estado= del listado del panel. Un valor que no es un estado se ignora (lista todos) en vez de mandarlo
// a la API, que respondería 400.
export function leerEstadoPedido(valor) {
  return typeof valor === "string" && Object.hasOwn(ESTADOS_PEDIDO, valor) ? valor : "";
}

// Botones que el panel ofrece en cada estado. Refleja los cambios que permite el backend
// (EstadoPedido.admiteCambioDelAdminA); si no coincidieran, el backend responde 409 y no cambia nada.
// confirmar: pregunta antes, para los cambios que no tienen vuelta atrás desde el panel.
export const CAMBIOS_DE_ESTADO = {
  PENDIENTE_PAGO: [
    {
      destino: "CANCELADO",
      texto: "Cancelar pedido",
      hecho: "Pedido cancelado.",
      confirmar: "¿Cancelar el pedido? Ya no se va a poder pagar.",
    },
  ],
  PAGADO: [{ destino: "ENTREGADO", texto: "Marcar como entregado", hecho: "Pedido marcado como entregado." }],
  // En revisión: se pagó un pedido que ya había vencido o tenía un problema. Si la perfumería
  // lo resuelve con el comprador, lo pasa a pagado y sigue el camino normal.
  REQUIERE_REVISION: [{ destino: "PAGADO", texto: "Marcar como pagado", hecho: "Pedido marcado como pagado." }],
};
