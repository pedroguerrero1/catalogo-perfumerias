import Link from "next/link";
import { notFound } from "next/navigation";
import SeccionProductos from "@/components/catalogo/SeccionProductos";
import { obtenerCategoriaPublica } from "@/services/catalogoPublicoService";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import { leerFiltros } from "@/utils/filtrosCatalogo";
import { cargarCatalogo, indexacionDelListado } from "../../cargarCatalogo";
import estilos from "./page.module.css";

// Página de categoría: /lumiere/categorias/decants (D-004, D-014). Es indexable con su propio título
// y descripción: "Decants | Perfumería Lumière" (el template del layout agrega la perfumería).
// Con búsqueda, filtros u otro orden pasa a noindex, igual que el inicio (D-032); sin filtros, canonical (D-034).
export async function generateMetadata({ params, searchParams }) {
  const { slug, categoria: slugCategoria } = await params;
  const [perfumeria, categoria] = await Promise.all([
    obtenerPerfumeriaPublica(slug),
    obtenerCategoriaPublica(slug, slugCategoria),
  ]);
  // Sin categoría: {} y quedan los metadatos de la 404 (ver el layout, D-029).
  if (!perfumeria || !categoria) {
    return {};
  }
  const parametros = await searchParams;
  const filtros = leerFiltros(parametros);
  delete filtros.categoria; // la de la URL no cuenta: la categoría es la de la página
  return {
    title: categoria.nombre,
    description: categoria.descripcion || `${categoria.nombre} en ${perfumeria.nombre}: precios y disponibilidad.`,
    ...indexacionDelListado(`/${slug}/categorias/${categoria.slug}`, filtros, parametros.pagina),
  };
}

export default async function PaginaCategoria({ params, searchParams }) {
  const { slug, categoria: slugCategoria } = await params;
  // Perfumería y categoría antes que el catálogo: si alguna no existe, 404 (y no la página de error).
  const [perfumeria, categoria] = await Promise.all([
    obtenerPerfumeriaPublica(slug),
    obtenerCategoriaPublica(slug, slugCategoria),
  ]);
  if (!perfumeria || !categoria) {
    notFound();
  }
  const ruta = `/${slug}/categorias/${categoria.slug}`;
  const catalogo = await cargarCatalogo({ slug, ruta, parametros: await searchParams, categoriaId: categoria.id });

  return (
    <main>
      <section className={`contenedor ${estilos.portada}`}>
        <nav aria-label="Ruta de navegación" className={estilos.migas}>
          <Link href={`/${slug}`}>Inicio</Link>
          <span aria-hidden="true">/</span>
          <span aria-current="page">{categoria.nombre}</span>
        </nav>
        <h1>{categoria.nombre}</h1>
        {categoria.descripcion && <p className={estilos.descripcion}>{categoria.descripcion}</p>}
      </section>
      <SeccionProductos
        slug={slug}
        ruta={ruta}
        catalogo={catalogo}
        pagosHabilitados={perfumeria.pagosHabilitados}
        mostrarFiltroCategoria={false}
      />
    </main>
  );
}
