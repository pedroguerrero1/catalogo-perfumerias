import FiltrosCatalogo from "./FiltrosCatalogo";
import GrillaProductos from "./GrillaProductos";
import Paginacion from "./Paginacion";
import { tieneFiltros } from "@/utils/filtrosCatalogo";
import estilos from "./SeccionProductos.module.css";

// Listado de productos con su cantidad, filtros, grilla y paginación. Lo usan el inicio y la página
// de categoría; los datos los trae cargarCatalogo. ruta es la URL de la página (formulario y paginación).
// pagosHabilitados: el de la perfumería, para los botones de compra de la grilla (D-036).
export default function SeccionProductos({ slug, ruta, catalogo, pagosHabilitados, mostrarFiltroCategoria = true }) {
  const { pagina, filtros, resultado, marcas, categorias } = catalogo;
  return (
    <section className="contenedor" aria-labelledby="titulo-productos">
      <div className={estilos.encabezado}>
        <h2 id="titulo-productos">Productos</h2>
        <p className={estilos.cantidad}>{textoCantidad(resultado.totalElementos, filtros.buscar)}</p>
      </div>
      <FiltrosCatalogo
        ruta={ruta}
        filtros={filtros}
        marcas={marcas}
        categorias={categorias}
        mostrarCategoria={mostrarFiltroCategoria}
      />
      <GrillaProductos
        productos={resultado.contenido}
        slugPerfumeria={slug}
        pagosHabilitados={pagosHabilitados}
        mensajeVacio={tieneFiltros(filtros) ? "No encontramos productos con esa búsqueda o esos filtros." : undefined}
      />
      <Paginacion pagina={pagina} totalPaginas={resultado.totalPaginas} ruta={ruta} parametros={filtros} />
    </section>
  );
}

// "26 productos", "1 producto", "3 resultados para “dior”".
function textoCantidad(total, buscar) {
  if (buscar) {
    return `${total} ${total === 1 ? "resultado" : "resultados"} para “${buscar}”`;
  }
  return `${total} ${total === 1 ? "producto" : "productos"}`;
}
