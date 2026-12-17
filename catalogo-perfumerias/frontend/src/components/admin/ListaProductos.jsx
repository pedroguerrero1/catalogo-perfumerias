"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useDatosPanel } from "@/hooks/useDatosPanel";
import { rutaListadoProductos } from "@/services/productosPanelService";
import { ORDEN_POR_DEFECTO, ORDENES_PRODUCTOS } from "@/utils/ordenProductosPanel";
import { urlDePagina } from "@/utils/paginacion";
import Paginacion from "@/components/catalogo/Paginacion";
import FilaProducto from "./FilaProducto";
import estilos from "./ListaProductos.module.css";

const RUTA_PANTALLA = "/admin/productos";

// Grilla de productos del panel: paginada y ordenable, con cambios rápidos en cada fila.
// pagina (desde 1) y orden vienen de la URL, ya validados por la página: recargar o volver atrás
// mantiene dónde estaba la persona.
export default function ListaProductos({ pagina, orden }) {
  const router = useRouter();
  const { datos, error, cargando } = useDatosPanel(rutaListadoProductos(pagina, orden));
  // Productos que cambiaron con un cambio rápido, por id. Pisan a los de la lista sin volver a pedirla.
  const [actualizados, setActualizados] = useState({});

  // El orden por defecto no va en la URL: una sola dirección para la vista inicial.
  const parametros = orden === ORDEN_POR_DEFECTO ? {} : { orden };

  function cambiarOrden(evento) {
    const nuevo = evento.target.value;
    // Cambiar el orden vuelve a la primera página.
    router.push(urlDePagina(RUTA_PANTALLA, nuevo === ORDEN_POR_DEFECTO ? {} : { orden: nuevo }, 1));
  }

  function actualizar(producto) {
    setActualizados((anteriores) => ({ ...anteriores, [producto.id]: producto }));
  }

  return (
    <main className={`contenedor ${estilos.pagina}`}>
      <div className={estilos.encabezado}>
        <h1>Productos</h1>
        <label className={estilos.orden}>
          Ordenar por
          <select value={orden} onChange={cambiarOrden}>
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

      {datos?.totalElementos === 0 && <p className={estilos.suave}>Todavía no cargaste productos.</p>}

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
