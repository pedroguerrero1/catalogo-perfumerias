import Link from "next/link";
import estilos from "./EncabezadoPerfumeria.module.css";

// Barra superior del catálogo de una perfumería. El logo se suma con las imágenes (Etapa 11).
export default function EncabezadoPerfumeria({ perfumeria }) {
  return (
    <header className={estilos.encabezado}>
      <div className={`contenedor ${estilos.barra}`}>
        <Link href={`/${perfumeria.slug}`} className={estilos.nombre}>
          {perfumeria.nombre}
        </Link>
      </div>
    </header>
  );
}
