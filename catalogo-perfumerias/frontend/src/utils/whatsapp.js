// Botón "Consultar por WhatsApp" del catálogo (spec.md, WhatsApp).
// El número sale de la configuración de la perfumería: nunca está escrito en el frontend.
import { formatearPrecio, nombreCompleto } from "./formato";

// Valores de ComportamientoSinStock en el backend (modelo-datos.md).
export const COMPORTAMIENTO_SIN_STOCK = {
  DESHABILITAR_BOTON: "DESHABILITAR_BOTON",
  MOSTRAR_BOTON: "MOSTRAR_BOTON",
};

// Con stock pregunta por el producto y su precio; sin stock, por la reposición (MOSTRAR_BOTON):
// el precio puede cambiar cuando vuelva, así que no se repite.
export function mensajeConsulta(producto) {
  const nombre = nombreCompleto(producto);
  return producto.disponible
    ? `Hola, quisiera consultar por ${nombre}, precio ${formatearPrecio(producto.precio)}.`
    : `Hola, quisiera saber si van a volver a tener ${nombre}.`;
}

// Link de click-to-chat. El número ya llega solo con dígitos y código de país (validado en el backend).
export function linkWhatsApp(numero, mensaje) {
  return `https://wa.me/${numero}?text=${encodeURIComponent(mensaje)}`;
}

// Qué muestra el botón de un producto: null si la perfumería no cargó WhatsApp (no hay a quién escribir).
// Sin stock y DESHABILITAR_BOTON (default): el botón se ve, deshabilitado y sin link, junto a "Sin stock".
export function botonWhatsApp(perfumeria, producto) {
  if (!perfumeria.whatsapp) {
    return null;
  }
  if (!producto.disponible && perfumeria.comportamientoSinStock !== COMPORTAMIENTO_SIN_STOCK.MOSTRAR_BOTON) {
    return { deshabilitado: true, href: null };
  }
  return { deshabilitado: false, href: linkWhatsApp(perfumeria.whatsapp, mensajeConsulta(producto)) };
}
