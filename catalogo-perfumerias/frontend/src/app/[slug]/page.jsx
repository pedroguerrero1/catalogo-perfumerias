import { notFound } from "next/navigation";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import estilos from "./page.module.css";

// Inicio de la perfumería. El listado de productos llega en la Etapa 9.
export default async function InicioPerfumeria({ params }) {
  const { slug } = await params;
  // Next renderiza el layout y la página en paralelo: que el layout verifique la perfumería
  // no impide que esta función corra. Cada una verifica por su cuenta; cache() evita la segunda llamada.
  const perfumeria = await obtenerPerfumeriaPublica(slug);
  if (!perfumeria) {
    notFound();
  }

  return (
    <main className={`contenedor ${estilos.portada}`}>
      <h1>{perfumeria.nombre}</h1>
      {perfumeria.descripcion && <p className={estilos.descripcion}>{perfumeria.descripcion}</p>}
    </main>
  );
}
