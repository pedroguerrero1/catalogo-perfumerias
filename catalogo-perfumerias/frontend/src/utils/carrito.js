// Operaciones del carrito (D-016): funciones puras sobre la lista de items, sin tocar localStorage.
// Las usa hooks/useCarrito.js, que se encarga de guardar.
//
// Cada item guarda una copia de lo que se muestra (nombre, precio, foto) para dibujar el carrito sin pedir nada
// a la API. Es solo para mostrar: al crear el pedido el backend toma precios y stock de la base, y el
// navegador manda únicamente productoId y cantidad (regla de pagos en CLAUDE.md).

// Igual que @Max de ItemPedidoRequestDTO en el backend.
export const CANTIDAD_MAXIMA = 99;

function acotar(cantidad) {
  return Math.min(Math.max(Math.trunc(cantidad) || 1, 1), CANTIDAD_MAXIMA);
}

// Lo que se guarda de un producto del catálogo público (ProductoPublicoResponseDTO).
function itemDesdeProducto(producto, cantidad) {
  return {
    productoId: producto.id,
    slug: producto.slug,
    nombre: producto.nombre,
    marca: producto.marca.nombre,
    mililitros: producto.mililitros,
    precio: producto.precio,
    imagenUrl: producto.imagenUrl ?? null,
    cantidad: acotar(cantidad),
  };
}

// Si el producto ya está, suma la cantidad (el backend no acepta un producto repetido en el pedido).
// Si no, lo agrega al final. La copia para mostrar se actualiza con los datos más nuevos del producto.
export function agregarProducto(items, producto, cantidad = 1) {
  const existente = items.find((item) => item.productoId === producto.id);
  if (!existente) {
    return [...items, itemDesdeProducto(producto, cantidad)];
  }
  return items.map((item) =>
    item === existente ? itemDesdeProducto(producto, item.cantidad + cantidad) : item,
  );
}

// Entre 1 y CANTIDAD_MAXIMA: para sacar un producto está quitarProducto.
export function cambiarCantidad(items, productoId, cantidad) {
  return items.map((item) => (item.productoId === productoId ? { ...item, cantidad: acotar(cantidad) } : item));
}

export function quitarProducto(items, productoId) {
  return items.filter((item) => item.productoId !== productoId);
}

// Para el contador del encabezado: 2 Sauvage + 1 Idôle = 3.
export function contarUnidades(items) {
  return items.reduce((total, item) => total + item.cantidad, 0);
}

// Total estimado con los precios guardados. Se suma en centavos enteros: 0.1 + 0.2 en decimales da 0.30000000000000004.
export function calcularTotal(items) {
  const centavos = items.reduce((total, item) => total + Math.round(item.precio * 100) * item.cantidad, 0);
  return centavos / 100;
}

// Lo que se guardó en localStorage, o [] si no hay nada o está roto (editado a mano, o de una versión vieja):
// un carrito dañado no puede romper la página.
export function leerCarrito(texto) {
  if (!texto) {
    return [];
  }
  try {
    const items = JSON.parse(texto);
    return Array.isArray(items) ? items.filter(esItemValido) : [];
  } catch {
    return [];
  }
}

function esItemValido(item) {
  return (
    item !== null &&
    typeof item === "object" &&
    Number.isInteger(item.productoId) &&
    Number.isInteger(item.cantidad) &&
    item.cantidad >= 1 &&
    item.cantidad <= CANTIDAD_MAXIMA &&
    typeof item.precio === "number" &&
    typeof item.nombre === "string"
  );
}
