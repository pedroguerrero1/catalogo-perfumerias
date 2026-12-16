import Link from "next/link";
import estilos from "./EncabezadoPerfumeria.module.css";

// Barra superior del catálogo de una perfumería: nombre y menú de categorías.
// El logo se suma con las imágenes (Etapa 11). Las categorías son solo las que tienen productos activos.
export default function EncabezadoPerfumeria({ perfumeria, categorias = [] }) {
  return (
    <header className={estilos.encabezado}>
      <div className={`contenedor ${estilos.barra}`}>
        <Link href={`/${perfumeria.slug}`} className={estilos.nombre}>
          {perfumeria.nombre}
        </Link>
        {categorias.length > 0 && (
          <nav aria-label="Categorías">
            <ul className={estilos.categorias}>
              {categorias.map((categoria) => (
                <li key={categoria.id}>
                  <Link href={`/${perfumeria.slug}/categorias/${categoria.slug}`} className={estilos.categoria}>
                    {categoria.nombre}
                  </Link>
                </li>
              ))}
            </ul>
          </nav>
        )}
      </div>
    </header>
  );
}
