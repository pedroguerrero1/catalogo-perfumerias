import { notFound } from "next/navigation";
import SeccionProductos from "@/components/catalogo/SeccionProductos";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import { leerFiltros, tieneFiltros } from "@/utils/filtrosCatalogo";
import { cargarCatalogo } from "./cargarCatalogo";
import estilos from "./page.module.css";

// Con búsqueda, filtros u otro orden: noindex, follow (D-032). La paginación sin filtros sí se indexa.
// El título lo pone el layout.
export async function generateMetadata({ searchParams }) {
  const filtros = leerFiltros(await searchParams);
  return tieneFiltros(filtros) ? { robots: { index: false, follow: true } } : {};
}

// Inicio de la perfumería: portada y catálogo con búsqueda, filtros, orden y paginación, todo en la URL.
// Se renderiza en el servidor (D-001): el HTML ya trae los productos, sin depender de JavaScript.
export default async function InicioPerfumeria({ params, searchParams }) {
  const { slug } = await params;
  // Next renderiza el layout y la página en paralelo: que el layout verifique la perfumería
  // no impide que esta función corra. Cada una verifica por su cuenta; cache() evita la segunda llamada.
  // Va antes que el catálogo y no en paralelo: si no existe, el 404 del listado terminaría
  // en la página de error en lugar de la 404.
  const perfumeria = await obtenerPerfumeriaPublica(slug);
  if (!perfumeria) {
    notFound();
  }
  const catalogo = await cargarCatalogo({ slug, ruta: `/${slug}`, parametros: await searchParams });

  return (
    <main>
      <section className={`contenedor ${estilos.portada}`}>
        <h1>{perfumeria.nombre}</h1>
        {perfumeria.descripcion && <p className={estilos.descripcion}>{perfumeria.descripcion}</p>}
      </section>
      <SeccionProductos slug={slug} ruta={`/${slug}`} catalogo={catalogo} />
    </main>
  );
}
