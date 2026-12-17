import Link from "next/link";
import { notFound } from "next/navigation";
import Carrito from "@/components/catalogo/Carrito";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import estilos from "./page.module.css";

// El carrito no se indexa: es distinto para cada visitante y no tiene contenido para buscadores.
export const metadata = {
  title: "Carrito",
  robots: { index: false, follow: false },
};

// /{slug}/carrito: el servidor manda solo el marco de la página; los productos los dibuja <Carrito>
// en el navegador, porque el carrito vive en localStorage (D-016).
// Sin Mercado Pago activo no hay compra online (D-036): se avisa en lugar de mostrar un carrito que no se puede pagar.
// La perfumería ya la pidió el layout: cache() hace que esta llamada no vuelva a la API.
export default async function PaginaCarrito({ params }) {
  const { slug } = await params;
  const perfumeria = await obtenerPerfumeriaPublica(slug);
  // El layout ya responde 404 si no existe; esto es por si la página se renderiza sola.
  if (!perfumeria) {
    notFound();
  }

  return (
    <main className={`contenedor ${estilos.pagina}`}>
      <h1>Carrito</h1>
      {perfumeria.pagosHabilitados ? (
        <Carrito slugPerfumeria={slug} />
      ) : (
        <p>
          {perfumeria.nombre} no tiene compras online por el momento.{" "}
          <Link href={`/${slug}`}>Ver los productos</Link>
        </p>
      )}
    </main>
  );
}
