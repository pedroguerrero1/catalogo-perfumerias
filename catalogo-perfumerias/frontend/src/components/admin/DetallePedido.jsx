"use client";

import { useState } from "react";
import Link from "next/link";
import { useSesion } from "@/context/SesionContext";
import { useDatosPanel } from "@/hooks/useDatosPanel";
import { cambiarEstadoPedido, rutaPedido } from "@/services/pedidosPanelService";
import { formatearPrecio } from "@/utils/formato";
import { CAMBIOS_DE_ESTADO, ENTREGAS, fechaHoraDe, horaDe } from "@/utils/pedidos";
import EtiquetaEstadoPedido from "./EtiquetaEstadoPedido";
import PagosPedido from "./PagosPedido";
import estilos from "./DetallePedido.module.css";

const RUTA_LISTADO = "/admin/pedidos";

// Detalle de un pedido en el panel: comprador, entrega, productos, pagos y los cambios de estado que se pueden
// hacer desde acá. Pagado lo marca solo el webhook de Mercado Pago (Etapa 13); el panel no lo ofrece,
// salvo para resolver un pedido en revisión.
export default function DetallePedido({ id }) {
  const { llamarApiConSesion } = useSesion();
  const carga = useDatosPanel(rutaPedido(id));
  // El pedido que devolvió el último cambio de estado: pisa al cargado sin volver a pedirlo.
  const [actualizado, setActualizado] = useState(null);
  const [aviso, setAviso] = useState(null);
  const [cambiando, setCambiando] = useState(false);

  const pedido = actualizado ?? carga.datos;

  async function cambiar({ destino, hecho, confirmar }) {
    if (confirmar && !window.confirm(confirmar)) {
      return;
    }
    setAviso(null);
    setCambiando(true);
    try {
      setActualizado(await cambiarEstadoPedido(llamarApiConSesion, id, destino));
      setAviso({ tipo: "exito", texto: hecho });
    } catch (e) {
      // 409: el pedido cambió mientras tanto (ej.: venció). Se vuelve a pedir para mostrar el estado real.
      setAviso({ tipo: "error", texto: e.message });
      setActualizado(null);
      carga.recargar();
    } finally {
      setCambiando(false);
    }
  }

  return (
    <main className={`contenedor ${estilos.pagina}`}>
      <Link href={RUTA_LISTADO} className={estilos.volver}>
        ← Pedidos
      </Link>
      <h1>{pedido ? `Pedido ${pedido.codigo}` : "Pedido"}</h1>

      <p role="status" className={estilos.exito}>
        {aviso?.tipo === "exito" ? aviso.texto : ""}
      </p>
      {aviso?.tipo === "error" && (
        <p role="alert" className={estilos.error}>
          {aviso.texto}
        </p>
      )}

      {carga.error?.status === 404 ? (
        <p className={estilos.suave}>
          No encontramos este pedido. <Link href={RUTA_LISTADO}>Volver al listado</Link>
        </p>
      ) : (
        carga.error && (
          <p role="alert" className={estilos.error}>
            {carga.error.message}
          </p>
        )
      )}

      {!pedido && carga.cargando && <p className={estilos.suave}>Cargando…</p>}

      {pedido && (
        <>
          <section className={estilos.resumen} aria-label="Estado del pedido">
            <EtiquetaEstadoPedido estado={pedido.estado} />
            <span className={estilos.suave}>Creado el {fechaHoraDe(pedido.creadoEn)}</span>
            {pedido.estado === "PENDIENTE_PAGO" && (
              <span className={estilos.suave}>Vence a las {horaDe(pedido.venceEn)} si no se paga</span>
            )}
            {pedido.pagadoEn && <span className={estilos.suave}>Pagado el {fechaHoraDe(pedido.pagadoEn)}</span>}
          </section>

          {CAMBIOS_DE_ESTADO[pedido.estado] && (
            <div className={estilos.acciones}>
              {CAMBIOS_DE_ESTADO[pedido.estado].map((cambio) => (
                <button
                  key={cambio.destino}
                  type="button"
                  onClick={() => cambiar(cambio)}
                  disabled={cambiando}
                  className={cambio.destino === "CANCELADO" ? "boton boton-secundario" : "boton"}
                >
                  {cambio.texto}
                </button>
              ))}
            </div>
          )}

          <section aria-labelledby="titulo-comprador">
            <h2 id="titulo-comprador" className={estilos.subtitulo}>
              Comprador
            </h2>
            <dl className={estilos.datos}>
              <dt>Nombre</dt>
              <dd>{pedido.compradorNombre}</dd>
              <dt>Email</dt>
              <dd>
                <a href={`mailto:${pedido.compradorEmail}`}>{pedido.compradorEmail}</a>
              </dd>
              <dt>Teléfono</dt>
              <dd>
                <a href={`tel:${pedido.compradorTelefono}`}>{pedido.compradorTelefono}</a>
              </dd>
              <dt>Entrega</dt>
              <dd>{ENTREGAS[pedido.tipoEntrega]}</dd>
              {pedido.tipoEntrega === "ENVIO" && (
                <>
                  <dt>Dirección</dt>
                  <dd>{pedido.direccionEntrega}</dd>
                </>
              )}
            </dl>
          </section>

          <section aria-labelledby="titulo-productos">
            <h2 id="titulo-productos" className={estilos.subtitulo}>
              Productos
            </h2>
            <ul className={estilos.items}>
              {pedido.items.map((item) => (
                <li key={item.productoId} className={estilos.item}>
                  <span>
                    {item.nombreProducto} {item.mililitros} ml
                    <span className={estilos.detalle}>
                      × {item.cantidad} · {formatearPrecio(item.precioUnitario)} c/u
                    </span>
                  </span>
                  <span>{formatearPrecio(item.subtotal)}</span>
                </li>
              ))}
            </ul>
            <p className={estilos.total}>
              <span>Total</span>
              <span>{formatearPrecio(pedido.total)}</span>
            </p>
          </section>

          <PagosPedido pedido={pedido} />
        </>
      )}
    </main>
  );
}
