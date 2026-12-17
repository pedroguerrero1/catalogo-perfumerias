import ListaEditable from "@/components/admin/ListaEditable";
import { RUTAS_PANEL } from "@/services/recursosPanelService";

// Componente de servidor solo para poner el título; la pantalla es cliente (D-001).
// El slug (URL pública) lo genera el backend al crear y no cambia al renombrar (D-014).
export const metadata = { title: "Categorías" };

export default function CategoriasPage() {
  return (
    <ListaEditable
      titulo="Categorías"
      rutaApi={RUTAS_PANEL.categorias}
      etiquetaNueva="Nueva categoría"
      largoNombre={80}
      conDescripcion
      largoDescripcion={500}
      textoVacio="Todavía no cargaste categorías (ej.: perfumes, cremas, body splash)."
    />
  );
}
