import { notFound, redirect } from "next/navigation";
import { listarCategorias, listarMarcas } from "@/services/catalogoPublicoService";
import { listarProductos } from "@/services/productoPublicoService";
import { hayQueLimpiar, leerFiltros } from "@/utils/filtrosCatalogo";
import { leerNumeroDePagina, urlDePagina } from "@/utils/paginacion";

// Lo que comparten el inicio (/lumiere) y la página de categoría (/lumiere/categorias/decants):
// leer página y filtros de la URL, limpiarla si hace falta y pedir los datos. No es una ruta: Next solo
// convierte en ruta los archivos con nombre reservado (page, layout...).
// Quien lo llama ya verificó que la perfumería existe: recién entonces se piden los datos en paralelo.
//
// ruta: la URL de la página, para limpiar la URL y armar la paginación.
// categoriaId: en la página de categoría, la categoría fija. Un ?categoria= en su URL se descarta.
export async function cargarCatalogo({ slug, ruta, parametros, categoriaId }) {
  const pagina = leerNumeroDePagina(parametros.pagina);
  if (pagina === null) {
    notFound();
  }
  const filtros = leerFiltros(parametros);
  if (categoriaId !== undefined) {
    delete filtros.categoria;
  }
  // El formulario GET manda también los campos vacíos (?buscar=dior&marca=&genero=). Se redirige a la URL
  // limpia: una sola URL por combinación de filtros (D-032). Lo mismo con ?pagina=1, que es la URL sin página.
  if (hayQueLimpiar(parametros, filtros) || parametros.pagina === "1") {
    redirect(urlDePagina(ruta, filtros, pagina));
  }

  const [resultado, marcas, categorias] = await Promise.all([
    listarProductos(slug, { ...filtros, categoria: categoriaId, pagina: pagina - 1 }),
    listarMarcas(slug),
    listarCategorias(slug),
  ]);
  // Una página más allá de la última no existe. La 1 sí, aunque no haya productos.
  if (pagina > 1 && pagina > resultado.totalPaginas) {
    notFound();
  }
  return { pagina, filtros, resultado, marcas, categorias };
}
