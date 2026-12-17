import Carrito from "@/components/catalogo/Carrito";
import estilos from "./page.module.css";

// El carrito no se indexa: es distinto para cada visitante y no tiene contenido para buscadores.
// La perfumería ya la verifica el layout (404 si no existe o está inactiva).
export const metadata = {
  title: "Carrito",
  robots: { index: false, follow: false },
};

// /{slug}/carrito: el servidor manda solo el marco de la página; los productos los dibuja <Carrito>
// en el navegador, porque el carrito vive en localStorage (D-016).
export default async function PaginaCarrito({ params }) {
  const { slug } = await params;

  return (
    <main className={`contenedor ${estilos.pagina}`}>
      <h1>Carrito</h1>
      <Carrito slugPerfumeria={slug} />
    </main>
  );
}
