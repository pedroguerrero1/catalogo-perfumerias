// Conversiones del formulario de producto del panel.
// Los inputs y selects trabajan con texto; la API espera ProductoRequestDTO con números, ids y null.
// Acá no se valida nada: un valor vacío o inválido va como null y el backend responde con su mensaje (D-035).

export const GENEROS = [
  { valor: "MUJER", texto: "Mujer" },
  { valor: "HOMBRE", texto: "Hombre" },
  { valor: "UNISEX", texto: "Unisex" },
];

// Largos de la V1, los mismos que valida ProductoRequestDTO. Solo evitan escribir de más.
export const LARGOS_PRODUCTO = {
  nombre: 150,
  descripcion: 2000,
  notas: 255,
};

const VACIO = {
  nombre: "",
  marcaId: "",
  categoriaId: "",
  tipoProductoId: "",
  genero: "",
  mililitros: "",
  precio: "",
  stock: "",
  descripcion: "",
  notasSalida: "",
  notasCorazon: "",
  notasFondo: "",
};

function texto(valor) {
  return valor === null || valor === undefined ? "" : String(valor);
}

// Producto de la API (ProductoResponseDTO) → valores del formulario. Sin producto: formulario vacío.
export function valoresDelProducto(producto) {
  if (!producto) {
    return { ...VACIO };
  }
  return {
    nombre: producto.nombre,
    marcaId: texto(producto.marca.id),
    categoriaId: texto(producto.categoria.id),
    tipoProductoId: texto(producto.tipoProducto.id),
    genero: producto.genero,
    mililitros: texto(producto.mililitros),
    precio: texto(producto.precio),
    stock: texto(producto.stock),
    descripcion: texto(producto.descripcion),
    notasSalida: texto(producto.notasSalida),
    notasCorazon: texto(producto.notasCorazon),
    notasFondo: texto(producto.notasFondo),
  };
}

// "" → null; si no, número. type="number" ya da "" cuando lo escrito no es un número.
function numeroONull(valor) {
  return valor === "" ? null : Number(valor);
}

// Valores del formulario → ProductoRequestDTO. Los textos opcionales van tal cual: el backend
// guarda "" como null y saca los espacios (Textos.opcional).
export function aProductoRequest(valores) {
  return {
    nombre: valores.nombre,
    marcaId: numeroONull(valores.marcaId),
    categoriaId: numeroONull(valores.categoriaId),
    tipoProductoId: numeroONull(valores.tipoProductoId),
    genero: valores.genero === "" ? null : valores.genero,
    mililitros: numeroONull(valores.mililitros),
    precio: numeroONull(valores.precio),
    stock: numeroONull(valores.stock),
    descripcion: valores.descripcion,
    notasSalida: valores.notasSalida,
    notasCorazon: valores.notasCorazon,
    notasFondo: valores.notasFondo,
  };
}
