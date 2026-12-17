import ListaProductos from "@/components/admin/ListaProductos";
import { leerNumeroDePagina } from "@/utils/paginacion";
import { leerOrdenProductos } from "@/utils/ordenProductosPanel";

export const metadata = { title: "Productos" };

// Lee la página y el orden de la URL en el servidor y se los pasa a la grilla, que es cliente (D-001).
// Así no hace falta useSearchParams, que en Next obliga a envolver el componente en Suspense.
// A diferencia del catálogo, un valor inválido no da 404: el panel no se indexa, así que se usa el de por defecto.
export default async function ProductosPage({ searchParams }) {
  const parametros = await searchParams;
  const pagina = leerNumeroDePagina(parametros.pagina) ?? 1;
  const orden = leerOrdenProductos(parametros.orden);

  return <ListaProductos pagina={pagina} orden={orden} />;
}
