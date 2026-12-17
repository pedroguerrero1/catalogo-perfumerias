// Formatos para mostrar datos en el catálogo.

const SIN_CENTAVOS = new Intl.NumberFormat("es-AR", { style: "currency", currency: "ARS", maximumFractionDigits: 0 });
const CON_CENTAVOS = new Intl.NumberFormat("es-AR", { style: "currency", currency: "ARS" });

// Pesos argentinos: 189000 → "$ 189.000"; 1500.5 → "$ 1.500,50". Los centavos solo aparecen si hay.
// El precio llega como número desde la API (BigDecimal en el backend, D-015).
export function formatearPrecio(precio) {
  return (Number.isInteger(precio) ? SIN_CENTAVOS : CON_CENTAVOS).format(precio);
}

// "Dior Sauvage EDP 100 ml": lo que la gente busca, y distingue el frasco del decant del mismo perfume.
// Lo usan el título del detalle (D-033) y el mensaje de WhatsApp.
export function nombreCompleto(producto) {
  return `${producto.marca.nombre} ${producto.nombre} ${producto.tipoProducto.nombre} ${producto.mililitros} ml`;
}

// Recorta un texto en el último espacio antes del largo máximo y agrega "…".
// Para la meta description: Google muestra unos 155-160 caracteres y corta el resto a mitad de palabra.
export function recortarTexto(texto, largoMaximo) {
  if (texto.length <= largoMaximo) {
    return texto;
  }
  const corte = texto.slice(0, largoMaximo - 1);
  const ultimoEspacio = corte.lastIndexOf(" ");
  return `${(ultimoEspacio > 0 ? corte.slice(0, ultimoEspacio) : corte).replace(/[\s.,;:]+$/, "")}…`;
}
