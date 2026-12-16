import PaginaMensaje from "@/components/PaginaMensaje";

// Página de la raíz "/". En el MVP cada perfumería vive en /{slug} (D-004);
// la raíz no tiene contenido propio todavía.
export default function Inicio() {
  return <PaginaMensaje titulo="Catálogo de Perfumerías" />;
}
