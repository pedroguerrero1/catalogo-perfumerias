import EditorProducto from "@/components/admin/EditorProducto";

// Ruta fija: le gana a /admin/productos/[id], así "nuevo" nunca se toma como un id.
export const metadata = { title: "Nuevo producto" };

export default function NuevoProductoPage() {
  return <EditorProducto />;
}
