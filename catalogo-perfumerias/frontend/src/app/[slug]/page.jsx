import { notFound } from "next/navigation";
import GrillaProductos from "@/components/catalogo/GrillaProductos";
import Paginacion from "@/components/catalogo/Paginacion";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import { listarProductos } from "@/services/productoPublicoService";
import { leerNumeroDePagina } from "@/utils/paginacion";
import estilos from "./page.module.css";

// Inicio de la perfumería: portada y catálogo paginado (?pagina=2). Se renderiza en el servidor (D-001):
// el HTML ya trae los productos, sin depender de JavaScript para que Google los vea.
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
  // La perfumería se busca antes que los productos, y no en paralelo: si no existe, el listado respondería
  // 404 y terminaría en la página de error en lugar de la 404.
  const resultado = await listarProductos(slug, { pagina: pagina - 1 });
  // Una página más allá de la última no existe. La 1 sí, aunque no haya productos: es el inicio.
  if (pagina > 1 && pagina > resultado.totalPaginas) {
    notFound();
  }

  return (
    <main>
      <section className={`contenedor ${estilos.portada}`}>
        <h1>{perfumeria.nombre}</h1>
        {perfumeria.descripcion && <p className={estilos.descripcion}>{perfumeria.descripcion}</p>}
      </section>
      <section className="contenedor" aria-labelledby="titulo-productos">
        <h2 id="titulo-productos" className={estilos.tituloSeccion}>
          Productos
        </h2>
        <GrillaProductos productos={resultado.contenido} slugPerfumeria={slug} />
        <Paginacion pagina={pagina} totalPaginas={resultado.totalPaginas} ruta={`/${slug}`} parametros={parametros} />
      </section>
    </main>
  );
}
