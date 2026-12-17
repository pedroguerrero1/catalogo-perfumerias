"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useDatosPanel } from "@/hooks/useDatosPanel";
import { rutaListadoProductos } from "@/services/productosPanelService";
import { LARGO_MAXIMO_BUSQUEDA, ORDEN_POR_DEFECTO, ORDENES_PRODUCTOS } from "@/utils/parametrosProductosPanel";
import { urlDePagina } from "@/utils/paginacion";
import Paginacion from "@/components/catalogo/Paginacion";
import FilaProducto from "./FilaProducto";
import estilos from "./ListaProductos.module.css";

const RUTA_PANTALLA = "/admin/productos";

// Parámetros de la URL sin los valores por defecto: una sola dirección para la vista inicial.
function parametrosDeUrl(orden, buscar) {
  const parametros = {};
  if (orden !== ORDEN_POR_DEFECTO) {
    parametros.orden = orden;
  }
  if (buscar) {
    parametros.buscar = buscar;
  }
  return parametros;
}

// Grilla de productos del panel: búsqueda, orden y paginación, con cambios rápidos en cada fila.
// pagina (desde 1), orden y buscar vienen de la URL, ya validados por la página: recargar o volver atrás
// mantiene dónde estaba la persona.
export default function ListaProductos({ pagina, orden, buscar = "" }) {
  const router = useRouter();
  const { datos, error, cargando } = useDatosPanel(rutaListadoProductos(pagina, orden, buscar));
  // Productos que cambiaron con un cambio rápido, por id. Pisan a los de la lista sin volver a pedirla.
  const [actualizados, setActualizados] = useState({});

  const parametros = parametrosDeUrl(orden, buscar);

  // Cambiar el orden o la búsqueda vuelve a la primera página.
  function ir(nuevoOrden, nuevaBusqueda) {
    router.push(urlDePagina(RUTA_PANTALLA, parametrosDeUrl(nuevoOrden, nuevaBusqueda), 1));
  }

  function buscarProductos(evento) {
    evento.preventDefault();
    ir(orden, new FormData(evento.currentTarget).get("buscar").trim());
  }

  function actualizar(producto) {
    setActualizados((anteriores) => ({ ...anteriores, [producto.id]: producto }));
  }

  return (
    <main className={`contenedor ${estilos.pagina}`}>
      <div className={estilos.encabezado}>
        <h1>Productos</h1>
        <Link href={`${RUTA_PANTALLA}/nuevo`} className="boton">
          Nuevo producto
        </Link>
      </div>

      <div className={estilos.barra}>
        <form role="search" onSubmit={buscarProductos} className={estilos.busqueda}>
          <label className={estilos.control}>
            Buscar por nombre o marca
            {/* key: si la búsqueda cambia desde afuera (botón atrás), el campo muestra la nueva. */}
            <input key={buscar} type="search" name="buscar" defaultValue={buscar} maxLength={LARGO_MAXIMO_BUSQUEDA} />
          </label>
          <button type="submit" className="boton">
            Buscar
          </button>
          {buscar && (
            <Link href={urlDePagina(RUTA_PANTALLA, parametrosDeUrl(orden, ""), 1)} className="boton boton-secundario">
              Limpiar
            </Link>
          )}
        </form>
        <label className={estilos.control}>
          Ordenar por
          <select value={orden} onChange={(evento) => ir(evento.target.value, buscar)}>
            {ORDENES_PRODUCTOS.map(({ valor, texto }) => (
              <option key={valor} value={valor}>
                {texto}
              </option>
            ))}
          </select>
        </label>
      </div>

      {error && (
        <p role="alert" className={estilos.error}>
          {error.message}
        </p>
      )}
      {!datos && cargando && <p className={estilos.suave}>Cargando…</p>}

      {datos?.totalElementos === 0 && (
        <p className={estilos.suave}>
          {buscar ? `No hay productos que coincidan con «${buscar}».` : "Todavía no cargaste productos."}
        </p>
      )}

      {/* Una página más allá de la última (ej.: ?pagina=99 de un enlace viejo). */}
      {datos?.totalElementos > 0 && datos.contenido.length === 0 && (
        <p className={estilos.suave}>
          Esta página no tiene productos. <Link href={urlDePagina(RUTA_PANTALLA, parametros, 1)}>Ir a la primera</Link>
        </p>
      )}

      {datos?.contenido.length > 0 && (
        <>
          <p className={estilos.suave}>
            {datos.totalElementos} {datos.totalElementos === 1 ? "producto" : "productos"}
            {buscar && ` para «${buscar}»`}
          </p>
          {/* En celulares la tabla se desplaza de costado en vez de aplastarse. */}
          <div className={estilos.desplazable}>
            <table className={estilos.tabla} aria-busy={cargando}>
              <thead>
                <tr>
                  <th scope="col">Producto</th>
                  <th scope="col">Precio</th>
                  <th scope="col">Stock</th>
                  <th scope="col">Visible</th>
                </tr>
              </thead>
              <tbody>
                {datos.contenido.map((producto) => (
                  <FilaProducto
                    key={producto.id}
                    producto={actualizados[producto.id] ?? producto}
                    alActualizar={actualizar}
                  />
                ))}
              </tbody>
            </table>
          </div>
          <Paginacion pagina={pagina} totalPaginas={datos.totalPaginas} ruta={RUTA_PANTALLA} parametros={parametros} />
        </>
      )}
    </main>
  );
}
