// Parámetros de la URL del listado de productos del panel: orden y búsqueda.
// Los órdenes son los mismos valores que el enum OrdenProducto del backend (D-025).
// Un valor que no está en la lista se ignora y queda el orden por defecto, en vez de mandarlo a la API,
// que respondería 400.

export const ORDEN_POR_DEFECTO = "NOMBRE";

// El mismo tope que valida el backend (@Size en ProductoController).
export const LARGO_MAXIMO_BUSQUEDA = 100;

export const ORDENES_PRODUCTOS = [
  { valor: "NOMBRE", texto: "Nombre (A-Z)" },
  { valor: "RECIENTES", texto: "Más recientes" },
  { valor: "STOCK_ASC", texto: "Menos stock primero" },
  { valor: "PRECIO_ASC", texto: "Precio: menor a mayor" },
  { valor: "PRECIO_DESC", texto: "Precio: mayor a menor" },
];

export function leerOrdenProductos(valor) {
  return ORDENES_PRODUCTOS.some((orden) => orden.valor === valor) ? valor : ORDEN_POR_DEFECTO;
}

// Texto de ?buscar=, sin espacios de los costados. Repetido en la URL o ausente: sin búsqueda.
// Más largo que el tope se recorta, para que un enlace pegado no termine en un 400.
export function leerBusquedaProductos(valor) {
  return typeof valor === "string" ? valor.trim().slice(0, LARGO_MAXIMO_BUSQUEDA) : "";
}
