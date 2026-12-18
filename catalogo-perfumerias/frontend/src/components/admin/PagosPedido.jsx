import { formatearPrecio } from "@/utils/formato";
import { ESTADOS_PAGO, avisoDePagos, fechaHoraDe } from "@/utils/pedidos";
import estilos from "./DetallePedido.module.css";

// Pagos de Mercado Pago de un pedido, tal como los registró el webhook. El número de operación sirve para
// buscar el pago en la cuenta de Mercado Pago de la perfumería, que es donde se reembolsa.
export default function PagosPedido({ pedido }) {
  const pagos = pedido.pagos ?? [];
  const aviso = avisoDePagos(pedido);

  return (
    <section aria-labelledby="titulo-pagos">
      <h2 id="titulo-pagos" className={estilos.subtitulo}>
        Pagos
      </h2>
      {aviso && (
        <p role="alert" className={estilos.error}>
          {aviso}
        </p>
      )}
      {pagos.length === 0 ? (
        <p className={estilos.suave}>Todavía no hay pagos de Mercado Pago para este pedido.</p>
      ) : (
        <ul className={estilos.items}>
          {pagos.map((pago) => (
            <li key={pago.mpPagoId} className={estilos.item}>
              <span>
                {ESTADOS_PAGO[pago.estado] ?? pago.estado}
                {pago.medioPago && ` · ${pago.medioPago}`}
                <span className={estilos.detalle}>
                  Operación {pago.mpPagoId} · {fechaHoraDe(pago.aprobadoEn ?? pago.creadoEn)}
                  {pago.estado !== "APROBADO" && pago.estadoDetalle && ` · ${pago.estadoDetalle}`}
                </span>
              </span>
              <span>{formatearPrecio(pago.monto)}</span>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
