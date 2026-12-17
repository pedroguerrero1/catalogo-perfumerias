import ListaEditable from "@/components/admin/ListaEditable";
import { RUTAS_PANEL } from "@/services/recursosPanelService";

// Componente de servidor solo para poner el título; la pantalla es cliente (D-001).
export const metadata = { title: "Marcas" };

export default function MarcasPage() {
  return (
    <ListaEditable
      titulo="Marcas"
      rutaApi={RUTAS_PANEL.marcas}
      etiquetaNueva="Nueva marca"
      largoNombre={80}
      textoVacio="Todavía no cargaste marcas."
    />
  );
}
