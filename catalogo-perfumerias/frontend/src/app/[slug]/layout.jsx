import { notFound } from "next/navigation";
import EncabezadoPerfumeria from "@/components/catalogo/EncabezadoPerfumeria";
import { listarCategorias } from "@/services/catalogoPublicoService";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import { variablesDeColor } from "@/utils/colores";
import { urlDelSitio } from "@/utils/sitio";

// Título y descripción de la perfumería (D-001). Las páginas internas (producto, categoría)
// van a poner su propio título, y el template le agrega el nombre de la perfumería al final.
export async function generateMetadata({ params }) {
  const { slug } = await params;
  const perfumeria = await obtenerPerfumeriaPublica(slug);
  // Sin perfumería no se llama a notFound() acá: el 404 lo dan el layout y la página.
  // Devolviendo {} quedan los metadatos de app/not-found.jsx ("Página no encontrada") en el HTML;
  // con notFound() en esta función, Next 16 manda la página sin <title>.
  if (!perfumeria) {
    return {};
  }
  return {
    // Dominio para las URLs relativas de las páginas de adentro: canonical y Open Graph del producto (D-033).
    metadataBase: urlDelSitio(),
    title: {
      default: perfumeria.seoTitulo,
      template: `%s | ${perfumeria.nombre}`,
    },
    description: perfumeria.seoDescripcion,
  };
}

// Layout de todo el catálogo de una perfumería: /{slug} y lo que cuelgue de ahí (D-004).
// Las rutas fijas como /admin tienen prioridad sobre [slug], así que nunca llegan acá.
export default async function PerfumeriaLayout({ children, params }) {
  const { slug } = await params;
  const perfumeria = await obtenerPerfumeriaPublica(slug);
  if (!perfumeria) {
    notFound();
  }
  // Menú de categorías: los enlaces a /{slug}/categorias/... que siguen la persona y Google.
  // Después de verificar la perfumería; cache() hace que la página no la vuelva a pedir.
  const categorias = await listarCategorias(slug);

  // Las variables de color de la perfumería valen para todo lo que está adentro: botones, foco, bordes.
  return (
    <div style={variablesDeColor(perfumeria.colorPrincipal)}>
      <EncabezadoPerfumeria perfumeria={perfumeria} categorias={categorias} />
      {children}
    </div>
  );
}
