import Link from "next/link";
import PaginaMensaje from "@/components/PaginaMensaje";

export const metadata = {
  title: "Página no encontrada",
};

// Página 404 de todo el sitio: URL inexistente o perfumería que no existe (notFound()).
// Next responde con status 404 y agrega noindex (D-029).
export default function NoEncontrado() {
  return (
    <PaginaMensaje
      titulo="Página no encontrada"
      accion={
        <Link href="/" className="boton boton-secundario">
          Ir al inicio
        </Link>
      }
    >
      La dirección que buscás no existe o ya no está disponible.
    </PaginaMensaje>
  );
}
