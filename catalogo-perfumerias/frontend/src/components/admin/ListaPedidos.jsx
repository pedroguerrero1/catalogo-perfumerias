"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useDatosPanel } from "@/hooks/useDatosPanel";
import { rutaListadoPedidos } from "@/services/pedidosPanelService";
import { formatearPrecio } from "@/utils/formato";
import { urlDePagina } from "@/utils/paginacion";
import { ENTREGAS, ESTADOS_PEDIDO, fechaHoraDe } from "@/utils/pedidos";
import Paginacion from "@/components/catalogo/Paginacion";
import EtiquetaEstadoPedido from "./EtiquetaEstadoPedido";
// La misma grilla que el listado de productos: tabla, barra de filtros y mensajes.
import estilos from "./ListaProductos.module.css";

const RUTA_PANTALLA = "/admin/pedidos";

// Listado de pedidos del panel, los más nuevos primero, con filtro por estado y paginación.
// pagina (desde 1) y estado vienen de la URL, ya validados por la página.
export default function ListaPedidos({ pagina, estado = "" }) {
  const router = useRouter();
  const { datos, error, cargando } = useDatosPanel(rutaListadoPedidos(pagina, estado));

  const parametros = estado ? { estado } : {};

  // Cambiar el filtro vuelve a la primera página.
  function filtrar(evento) {
    const nuevo = evento.target.value;
    router.push(urlDePagina(RUTA_PANTALLA, nuevo ? { estado: nuevo } : {}, 1));
  }

  return (
    <main className={`contenedor ${estilos.pagina}`}>
      <h1>Pedidos</h1>

      <div className={estilos.barra}>
        <label className={estilos.control}>
          Estado
          <select value={estado} onChange={filtrar}>
            <option value="">Todos</option>
            {Object.entries(ESTADOS_PEDIDO).map(([valor, { nombre }]) => (
              <option key={valor} value={valor}>
                {nombre}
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
          {estado ? `No hay pedidos en estado «${ESTADOS_PEDIDO[estado].nombre}».` : "Todavía no recibiste pedidos."}
        </p>
      )}

      {datos?.totalElementos > 0 && datos.contenido.length === 0 && (
        <p className={estilos.suave}>
          Esta página no tiene pedidos. <Link href={urlDePagina(RUTA_PANTALLA, parametros, 1)}>Ir a la primera</Link>
        </p>
      )}

      {datos?.contenido.length > 0 && (
        <>
          <p className={estilos.suave}>
            {datos.totalElementos} {datos.totalElementos === 1 ? "pedido" : "pedidos"}
          </p>
          <div className={estilos.desplazable}>
            <table className={estilos.tabla} aria-busy={cargando}>
              <thead>
                <tr>
                  <th scope="col">Pedido</th>
                  <th scope="col">Fecha</th>
                  <th scope="col">Entrega</th>
                  <th scope="col">Total</th>
                  <th scope="col">Estado</th>
                </tr>
              </thead>
              <tbody>
                {datos.contenido.map((pedido) => (
                  <tr key={pedido.id}>
                    <td>
                      <Link href={`${RUTA_PANTALLA}/${pedido.id}`} className={estilos.nombre}>
                        {pedido.codigo}
                      </Link>
                      <span className={estilos.detalle}>{pedido.compradorNombre}</span>
                    </td>
                    <td>{fechaHoraDe(pedido.creadoEn)}</td>
                    <td>{ENTREGAS[pedido.tipoEntrega]}</td>
                    <td>{formatearPrecio(pedido.total)}</td>
                    <td>
                      <EtiquetaEstadoPedido estado={pedido.estado} />
                    </td>
                  </tr>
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
