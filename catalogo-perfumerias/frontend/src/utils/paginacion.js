// Paginación del catálogo en la URL. La persona ve páginas desde 1 (?pagina=2);
// la API cuenta desde 0 (D-025). La conversión se hace en un solo lugar: acá y en la página.

// Número de página de ?pagina=. Sin el parámetro es la 1. Un valor que no es un entero positivo
// ("abc", "0", "1.5", o el parámetro repetido) devuelve null: la página responde 404, así
// Google no indexa variantes inventadas de la misma URL.
export function leerNumeroDePagina(valor) {
  if (valor === undefined) {
    return 1;
  }
  if (typeof valor !== "string" || !/^[1-9]\d{0,5}$/.test(valor)) {
    return null;
  }
  return Number(valor);
}

// URL de una página conservando los demás parámetros (los filtros de la tarea 9.6).
// La página 1 va sin ?pagina=: una sola URL para la primera página.
export function urlDePagina(ruta, parametros, pagina) {
  const query = new URLSearchParams();
  for (const [nombre, valor] of Object.entries(parametros)) {
    if (nombre !== "pagina" && typeof valor === "string" && valor !== "") {
      query.set(nombre, valor);
    }
  }
  if (pagina > 1) {
    query.set("pagina", String(pagina));
  }
  const texto = query.toString();
  return texto ? `${ruta}?${texto}` : ruta;
}
