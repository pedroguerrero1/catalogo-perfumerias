// Filtros del catálogo en la URL (D-031): /lumiere?buscar=sauv&marca=3&genero=HOMBRE&orden=PRECIO_ASC.
// Los nombres son los mismos que los del endpoint del backend, así se pasan tal cual a la API.

export const GENEROS = [
  { valor: "HOMBRE", nombre: "Hombre" },
  { valor: "MUJER", nombre: "Mujer" },
  { valor: "UNISEX", nombre: "Unisex" },
];

// El primero es el orden por defecto del backend: no hace falta ponerlo en la URL.
export const ORDENES = [
  { valor: "NOMBRE", nombre: "Nombre (A-Z)" },
  { valor: "PRECIO_ASC", nombre: "Menor precio" },
  { valor: "PRECIO_DESC", nombre: "Mayor precio" },
];

const ORDEN_POR_DEFECTO = ORDENES[0].valor;
const LARGO_MAXIMO_BUSQUEDA = 100; // el mismo tope que valida el backend
const ID = /^[1-9]\d{0,17}$/;
const PRECIO = /^\d{1,10}(\.\d{1,2})?$/;

// Se queda solo con los filtros válidos, como texto y en un orden fijo (el mismo del formulario).
// Un valor inválido (?marca=abc, ?genero=OTRO) se ignora: el backend respondería 400 y la persona vería
// la página de error por una URL mal escrita. Un parámetro repetido llega como lista y también se ignora.
export function leerFiltros(parametros) {
  const texto = (nombre) => (typeof parametros[nombre] === "string" ? parametros[nombre].trim() : "");
  const filtros = {};

  const buscar = texto("buscar").slice(0, LARGO_MAXIMO_BUSQUEDA);
  if (buscar) filtros.buscar = buscar;
  if (ID.test(texto("marca"))) filtros.marca = texto("marca");
  if (ID.test(texto("categoria"))) filtros.categoria = texto("categoria");
  if (GENEROS.some((genero) => genero.valor === texto("genero"))) filtros.genero = texto("genero");
  if (PRECIO.test(texto("precioMin"))) filtros.precioMin = texto("precioMin");
  if (PRECIO.test(texto("precioMax"))) filtros.precioMax = texto("precioMax");
  const orden = texto("orden");
  if (orden !== ORDEN_POR_DEFECTO && ORDENES.some((opcion) => opcion.valor === orden)) filtros.orden = orden;

  return filtros;
}

// Con búsqueda, filtros u otro orden la página no se indexa (spec.md, SEO): son combinaciones casi
// infinitas del mismo catálogo, sin contenido propio.
export function tieneFiltros(filtros) {
  return Object.keys(filtros).length > 0;
}

// Compara los parámetros conocidos que llegaron con los que quedan después de limpiarlos.
// Si difieren (campos vacíos del formulario, valores inválidos), la página redirige a la URL limpia.
// Los parámetros desconocidos (?utm_source=, ?fbclid=) no cuentan: no se tocan.
export function hayQueLimpiar(parametros, filtrosLimpios) {
  const conocidos = ["buscar", "marca", "categoria", "genero", "precioMin", "precioMax", "orden"];
  return conocidos.some((nombre) => parametros[nombre] !== undefined && parametros[nombre] !== filtrosLimpios[nombre]);
}
