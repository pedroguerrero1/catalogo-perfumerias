// Formatos para mostrar datos en el catálogo.

const SIN_CENTAVOS = new Intl.NumberFormat("es-AR", { style: "currency", currency: "ARS", maximumFractionDigits: 0 });
const CON_CENTAVOS = new Intl.NumberFormat("es-AR", { style: "currency", currency: "ARS" });

// Pesos argentinos: 189000 → "$ 189.000"; 1500.5 → "$ 1.500,50". Los centavos solo aparecen si hay.
// El precio llega como número desde la API (BigDecimal en el backend, D-015).
export function formatearPrecio(precio) {
  return (Number.isInteger(precio) ? SIN_CENTAVOS : CON_CENTAVOS).format(precio);
}
