import Link from "next/link";

// Página 404 de todo el sitio: URL inexistente o perfumería que no existe (notFound()).
// Next responde con status 404, así Google no la indexa.
export const metadata = {
  title: "Página no encontrada",
};

export default function NoEncontrado() {
  return (
    <main>
      <h1>Página no encontrada</h1>
      <p>La dirección que buscás no existe o ya no está disponible.</p>
      <Link href="/">Ir al inicio</Link>
    </main>
  );
}
