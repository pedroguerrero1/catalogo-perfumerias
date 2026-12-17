import Link from "next/link";
import { notFound } from "next/navigation";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import { obtenerProductoPublico } from "@/services/productoPublicoService";
import { GENEROS } from "@/utils/filtrosCatalogo";
import { formatearPrecio, recortarTexto } from "@/utils/formato";
import estilos from "./page.module.css";

const LARGO_DESCRIPCION = 160; // lo que Google muestra de la meta description

// "Dior Sauvage EDP 100 ml": lo que la gente busca, y distingue el frasco del decant del mismo perfume.
function nombreCompleto(producto) {
  return `${producto.marca.nombre} ${producto.nombre} ${producto.tipoProducto.nombre} ${producto.mililitros} ml`;
}

// Siempre arranca con el producto, la perfumería y el precio: así es única aunque la descripción
// cargada sea corta o falte. La descripción del producto completa el resto.
function descripcionSeo(producto, perfumeria) {
  const base = `${nombreCompleto(producto)} en ${perfumeria.nombre}: ${formatearPrecio(producto.precio)}.`;
  return recortarTexto(producto.descripcion ? `${base} ${producto.descripcion}` : base, LARGO_DESCRIPCION);
}

// Detalle de producto (D-033): título "Dior Sauvage EDP 100 ml | Perfumería Lumière" (template del layout),
// canonical a la URL sin parámetros y Open Graph para compartirlo por WhatsApp o redes.
export async function generateMetadata({ params }) {
  const { slug, producto: slugProducto } = await params;
  const [perfumeria, producto] = await Promise.all([
    obtenerPerfumeriaPublica(slug),
    obtenerProductoPublico(slug, slugProducto),
  ]);
  // Sin producto: {} y quedan los metadatos de la 404 (D-029).
  if (!perfumeria || !producto) {
    return {};
  }
  const titulo = nombreCompleto(producto);
  const descripcion = descripcionSeo(producto, perfumeria);
  // Relativa: metadataBase (layout de la perfumería) le pone el dominio.
  const url = `/${perfumeria.slug}/productos/${producto.slug}`;
  // La foto del producto o, mientras no tenga (Etapa 11), el logo de la perfumería.
  const imagen = producto.imagenUrl || perfumeria.logoUrl;

  return {
    title: titulo,
    description: descripcion,
    alternates: { canonical: url },
    openGraph: {
      type: "website",
      title: titulo,
      description: descripcion,
      url,
      siteName: perfumeria.nombre,
      locale: "es_AR",
      ...(imagen && { images: [{ url: imagen, alt: titulo }] }),
    },
  };
}

export default async function PaginaProducto({ params }) {
  const { slug, producto: slugProducto } = await params;
  const [perfumeria, producto] = await Promise.all([
    obtenerPerfumeriaPublica(slug),
    obtenerProductoPublico(slug, slugProducto),
  ]);
  // Inexistente, de otra perfumería o inactivo: 404 (D-009). Sin stock sí se muestra, marcado (spec.md, Stock).
  if (!perfumeria || !producto) {
    notFound();
  }
  const genero = GENEROS.find((opcion) => opcion.valor === producto.genero)?.nombre;
  const notas = [
    ["Salida", producto.notasSalida],
    ["Corazón", producto.notasCorazon],
    ["Fondo", producto.notasFondo],
  ].filter(([, valor]) => valor);

  return (
    <main className={`contenedor ${estilos.pagina}`}>
      <nav aria-label="Ruta de navegación" className={estilos.migas}>
        <Link href={`/${slug}`}>Inicio</Link>
        <span aria-hidden="true">/</span>
        <Link href={`/${slug}/categorias/${producto.categoria.slug}`}>{producto.categoria.nombre}</Link>
        <span aria-hidden="true">/</span>
        <span aria-current="page">{producto.nombre}</span>
      </nav>

      <article className={estilos.producto}>
        {/* Lugar de la foto hasta la Etapa 11, con la misma proporción que en la grilla. */}
        <div className={estilos.imagen} aria-hidden="true">
          <span>{producto.marca.nombre}</span>
        </div>

        <div className={estilos.datos}>
          <p className={estilos.marca}>{producto.marca.nombre}</p>
          <h1 className={estilos.nombre}>{producto.nombre}</h1>
          <p className={estilos.presentacion}>
            {producto.tipoProducto.nombre} · {producto.mililitros} ml{genero && ` · ${genero}`}
          </p>
          <p className={estilos.precio}>{formatearPrecio(producto.precio)}</p>
          <p className={producto.disponible ? estilos.disponible : estilos.sinStock}>
            {producto.disponible ? "Disponible" : "Sin stock"}
          </p>

          {producto.descripcion && <p className={estilos.descripcion}>{producto.descripcion}</p>}

          {notas.length > 0 && (
            <section className={estilos.notas} aria-labelledby="titulo-notas">
              <h2 id="titulo-notas">Notas olfativas</h2>
              <dl>
                {notas.map(([nombre, valor]) => (
                  <div key={nombre}>
                    <dt>{nombre}</dt>
                    <dd>{valor}</dd>
                  </div>
                ))}
              </dl>
            </section>
          )}
        </div>
      </article>
    </main>
  );
}
