import Link from "next/link";
import { GENEROS, ORDENES } from "@/utils/filtrosCatalogo";
import estilos from "./FiltrosCatalogo.module.css";

// Búsqueda, filtros y orden del catálogo (D-032). Es un <form method="get"> común: al enviarlo, el navegador
// navega a {ruta}?buscar=...&marca=... y el servidor arma la página. Funciona sin JavaScript,
// la URL se puede compartir y el botón "atrás" vuelve al filtro anterior.
// No lleva "pagina": cambiar un filtro vuelve a la primera página.
// La búsqueda queda siempre a la vista; el resto va en un <details> (desplegable nativo, sin JavaScript),
// abierto si hay algún filtro aplicado para que se vea qué está filtrando.
// ruta: la página que se filtra (inicio o categoría). En la página de categoría no se muestra su select.
export default function FiltrosCatalogo({ ruta, filtros, marcas, categorias, mostrarCategoria = true }) {
  const hayFiltrosAplicados = ["categoria", "marca", "genero", "precioMin", "precioMax", "orden"].some(
    (nombre) => filtros[nombre],
  );

  return (
    <form method="get" action={ruta} role="search" className={estilos.formulario}>
      <div className={estilos.busqueda}>
        <input
          type="search"
          name="buscar"
          defaultValue={filtros.buscar ?? ""}
          placeholder="Buscar por nombre o marca"
          aria-label="Buscar productos"
          maxLength={100}
          className={estilos.campo}
        />
        <button type="submit" className="boton">
          Buscar
        </button>
      </div>

      <details open={hayFiltrosAplicados} className={estilos.desplegable}>
        <summary className={estilos.titulo}>Filtros y orden</summary>
        <div className={estilos.grilla}>
          {mostrarCategoria && (
            <label className={estilos.etiqueta}>
              Categoría
              <select name="categoria" defaultValue={filtros.categoria ?? ""} className={estilos.campo}>
                <option value="">Todas</option>
                {categorias.map((categoria) => (
                  <option key={categoria.id} value={String(categoria.id)}>
                    {categoria.nombre}
                  </option>
                ))}
              </select>
            </label>
          )}

          <label className={estilos.etiqueta}>
            Marca
            <select name="marca" defaultValue={filtros.marca ?? ""} className={estilos.campo}>
              <option value="">Todas</option>
              {marcas.map((marca) => (
                <option key={marca.id} value={String(marca.id)}>
                  {marca.nombre}
                </option>
              ))}
            </select>
          </label>

          <label className={estilos.etiqueta}>
            Género
            <select name="genero" defaultValue={filtros.genero ?? ""} className={estilos.campo}>
              <option value="">Todos</option>
              {GENEROS.map((genero) => (
                <option key={genero.valor} value={genero.valor}>
                  {genero.nombre}
                </option>
              ))}
            </select>
          </label>

          <label className={estilos.etiqueta}>
            Ordenar por
            <select name="orden" defaultValue={filtros.orden ?? ORDENES[0].valor} className={estilos.campo}>
              {ORDENES.map((orden) => (
                <option key={orden.valor} value={orden.valor}>
                  {orden.nombre}
                </option>
              ))}
            </select>
          </label>

          <label className={estilos.etiqueta}>
            Precio desde
            <input
              type="number"
              name="precioMin"
              min="0"
              step="0.01"
              inputMode="decimal"
              defaultValue={filtros.precioMin ?? ""}
              className={estilos.campo}
            />
          </label>

          <label className={estilos.etiqueta}>
            Precio hasta
            <input
              type="number"
              name="precioMax"
              min="0"
              step="0.01"
              inputMode="decimal"
              defaultValue={filtros.precioMax ?? ""}
              className={estilos.campo}
            />
          </label>

          <div className={estilos.acciones}>
            <button type="submit" className="boton">
              Aplicar
            </button>
            <Link href={ruta} className="boton boton-secundario">
              Limpiar
            </Link>
          </div>
        </div>
      </details>
    </form>
  );
}
