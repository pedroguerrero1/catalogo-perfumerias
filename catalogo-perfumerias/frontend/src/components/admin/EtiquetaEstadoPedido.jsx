import { ESTADOS_PEDIDO } from "@/utils/pedidos";
import estilos from "./EtiquetaEstadoPedido.module.css";

// Estado del pedido con un color por grupo, para leer el listado de un vistazo:
// lo que hay que hacer (pagado, en revisión) resalta; lo terminado se apaga.
export default function EtiquetaEstadoPedido({ estado }) {
  return <span className={`${estilos.etiqueta} ${estilos[estado] ?? ""}`}>{ESTADOS_PEDIDO[estado]?.nombre ?? estado}</span>;
}
