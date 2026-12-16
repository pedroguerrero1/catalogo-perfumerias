import { notFound, redirect } from "next/navigation";
import FiltrosCatalogo from "@/components/catalogo/FiltrosCatalogo";
import GrillaProductos from "@/components/catalogo/GrillaProductos";
import Paginacion from "@/components/catalogo/Paginacion";
import { listarCategorias, listarMarcas } from "@/services/catalogoPublicoService";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import { listarProductos } from "@/services/productoPublicoService";
import { hayQueLimpiar, leerFiltros, tieneFiltros } from "@/utils/filtrosCatalogo";
import { leerNumeroDePagina, urlDePagina } from "@/utils/paginacion";
import estilos from "./page.module.css";

// Con búsqueda, filtros u otro orden: noindex, follow. Google no indexa combinaciones de filtros
// (contenido repetido), pero sigue los enlaces a los productos. La paginación sin filtros sí se indexa.
// El título lo pone el layout.
export async function generateMetadata({ searchParams }) {
  const filtros = leerFiltros(await searchParams);
  return tieneFiltros(filtros) ? { robots: { index: false, follow: true } } : {};
}

// Inicio de la perfumería: portada y catálogo con búsqueda, filtros, orden y paginación, todo en la URL.
// Se renderiza en el servidor (D-001): el HTML ya trae los productos, sin depender de JavaScript.
export default async function InicioPerfumeria({ params, searchParams }) {
  const { slug } = await params;
  const parametros = await searchParams;
  // Next renderiza el layout y la página en paralelo: que el layout verifique la perfumería
  // no impide que esta función corra. Cada una verifica por su cuenta; cache() evita la segunda llamada.
  const perfumeria = await obtenerPerfumeriaPublica(slug);
  if (!perfumeria) {
    notFound();
  }

  const pagina = leerNumeroDePagina(parametros.pagina);
  if (pagina === null) {
    notFound();
  }
  const filtros = leerFiltros(parametros);
  // El formulario GET manda también los campos vacíos (?buscar=dior&marca=&genero=). Se redirige a la URL
  // limpia: una sola URL por combinación de filtros, y la barra de direcciones queda legible.
  if (hayQueLimpiar(parametros, filtros)) {
    redirect(urlDePagina(`/${slug}`, filtros, pagina));
  }

  // La perfumería ya se verificó: recién ahora se piden en paralelo productos y opciones de los filtros.
  // Antes, si no existía, el 404 del listado terminaría en la página de error en lugar de la 404.
  const [resultado, marcas, categorias] = await Promise.all([
    listarProductos(slug, { ...filtros, pagina: pagina - 1 }),
    listarMarcas(slug),
    listarCategorias(slug),
  ]);
  // Una página más allá de la última no existe. La 1 sí, aunque no haya productos: es el inicio.
  if (pagina > 1 && pagina > resultado.totalPaginas) {
    notFound();
  }

  const filtrando = tieneFiltros(filtros);
  return (
    <main>
      <section className={`contenedor ${estilos.portada}`}>
        <h1>{perfumeria.nombre}</h1>
        {perfumeria.descripcion && <p className={estilos.descripcion}>{perfumeria.descripcion}</p>}
      </section>
      <section className="contenedor" aria-labelledby="titulo-productos">
        <div className={estilos.encabezadoSeccion}>
          <h2 id="titulo-productos">Productos</h2>
          <p className={estilos.cantidad}>{textoCantidad(resultado.totalElementos, filtros.buscar)}</p>
        </div>
        <FiltrosCatalogo slug={slug} filtros={filtros} marcas={marcas} categorias={categorias} />
        <GrillaProductos
          productos={resultado.contenido}
          slugPerfumeria={slug}
          mensajeVacio={filtrando ? "No encontramos productos con esa búsqueda o esos filtros." : undefined}
        />
        <Paginacion pagina={pagina} totalPaginas={resultado.totalPaginas} ruta={`/${slug}`} parametros={filtros} />
      </section>
    </main>
  );
}

// "26 productos", "1 producto", "3 resultados para “dior”".
function textoCantidad(total, buscar) {
  if (buscar) {
    return `${total} ${total === 1 ? "resultado" : "resultados"} para “${buscar}”`;
  }
  return `${total} ${total === 1 ? "producto" : "productos"}`;
}
