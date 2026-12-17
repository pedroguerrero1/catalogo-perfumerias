import ListaPedidos from "@/components/admin/ListaPedidos";
import { leerNumeroDePagina } from "@/utils/paginacion";
import { leerEstadoPedido } from "@/utils/pedidos";

export const metadata = { title: "Pedidos" };

// Lee la página y el estado de la URL en el servidor y se los pasa al listado, que es cliente (D-001),
// igual que el listado de productos. Un valor inválido no da 404: el panel no se indexa.
export default async function PedidosPage({ searchParams }) {
  const parametros = await searchParams;
  const pagina = leerNumeroDePagina(parametros.pagina) ?? 1;
  const estado = leerEstadoPedido(parametros.estado);

  return <ListaPedidos pagina={pagina} estado={estado} />;
}
