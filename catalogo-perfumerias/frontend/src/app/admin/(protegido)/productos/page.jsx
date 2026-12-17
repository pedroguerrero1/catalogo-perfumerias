import ListaProductos from "@/components/admin/ListaProductos";
import { leerNumeroDePagina } from "@/utils/paginacion";
import { leerBusquedaProductos, leerOrdenProductos } from "@/utils/parametrosProductosPanel";

export const metadata = { title: "Productos" };

// Lee la página, el orden y la búsqueda de la URL en el servidor y se los pasa a la grilla, que es cliente (D-001).
// Así no hace falta useSearchParams, que en Next obliga a envolver el componente en Suspense.
// A diferencia del catálogo, un valor inválido no da 404: el panel no se indexa, así que se usa el de por defecto.
export default async function ProductosPage({ searchParams }) {
  const parametros = await searchParams;
  const pagina = leerNumeroDePagina(parametros.pagina) ?? 1;
  const orden = leerOrdenProductos(parametros.orden);
  const buscar = leerBusquedaProductos(parametros.buscar);

  return <ListaProductos pagina={pagina} orden={orden} buscar={buscar} />;
}
