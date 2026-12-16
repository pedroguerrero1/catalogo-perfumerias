import Link from "next/link";
import { urlDePagina } from "@/utils/paginacion";
import estilos from "./Paginacion.module.css";

// Anterior / Siguiente con enlaces comunes: funciona sin JavaScript y Google puede seguirlos.
// pagina empieza en 1 (la que ve la persona). Con una sola página no se muestra nada.
export default function Paginacion({ pagina, totalPaginas, ruta, parametros = {} }) {
  if (totalPaginas <= 1) {
    return null;
  }
  return (
    <nav aria-label="Paginación" className={estilos.paginacion}>
      {pagina > 1 ? (
        <Link href={urlDePagina(ruta, parametros, pagina - 1)} rel="prev" className="boton boton-secundario">
          Anterior
        </Link>
      ) : (
        <span />
      )}
      <p className={estilos.estado}>
        Página {pagina} de {totalPaginas}
      </p>
      {pagina < totalPaginas ? (
        <Link href={urlDePagina(ruta, parametros, pagina + 1)} rel="next" className="boton boton-secundario">
          Siguiente
        </Link>
      ) : (
        <span />
      )}
    </nav>
  );
}
