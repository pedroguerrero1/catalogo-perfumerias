import ListaEditable from "@/components/admin/ListaEditable";
import { RUTAS_PANEL } from "@/services/recursosPanelService";

// Componente de servidor solo para poner el título; la pantalla es cliente (D-001).
export const metadata = { title: "Tipos de producto" };

export default function TiposProductoPage() {
  return (
    <ListaEditable
      titulo="Tipos de producto"
      rutaApi={RUTAS_PANEL.tiposProducto}
      etiquetaNueva="Nuevo tipo de producto"
      largoMaximo={50}
      textoVacio="Todavía no cargaste tipos de producto (ej.: EDP, EDT, decant)."
    />
  );
}
