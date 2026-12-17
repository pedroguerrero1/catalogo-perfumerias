import { notFound } from "next/navigation";
import { obtenerPedidoPublico } from "@/services/pedidoPublicoService";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import { formatearPrecio } from "@/utils/formato";
import { enlaceCoordinarEntrega, ENTREGAS, ESTADOS_PEDIDO, horaDe } from "@/utils/pedidos";
import estilos from "./page.module.css";

// Cada pedido es privado de quien tiene el código: ni se indexa ni se siguen sus enlaces.
export async function generateMetadata({ params }) {
  const { codigo } = await params;
  return {
    title: `Pedido ${codigo.toUpperCase()}`,
    robots: { index: false, follow: false },
  };
}

// /{slug}/pedido/{codigo}: el estado del pedido, consultado al backend en cada visita (modelo-datos.md, paso 4).
// Solo muestra: no confirma ningún pago, eso lo hace el webhook de Mercado Pago (regla de pagos en CLAUDE.md).
// La API no manda los datos del comprador, así que tampoco hay nada personal para mostrar acá.
export default async function PaginaPedido({ params }) {
  const { slug, codigo } = await params;
  const [perfumeria, pedido] = await Promise.all([obtenerPerfumeriaPublica(slug), obtenerPedidoPublico(slug, codigo)]);
  // Código inexistente o de otra perfumería: el mismo 404 (D-013).
  if (!perfumeria || !pedido) {
    notFound();
  }
  const estado = ESTADOS_PEDIDO[pedido.estado];
  const whatsapp = enlaceCoordinarEntrega(pedido, perfumeria.whatsapp);

  return (
    <main className={`contenedor ${estilos.pagina}`}>
      <header className={estilos.encabezado}>
        <p className={estilos.etiqueta}>Pedido</p>
        <h1 className={estilos.codigo}>{pedido.codigo}</h1>
        <p className={`${estilos.estado} ${estilos[pedido.estado] ?? ""}`}>{estado.nombre}</p>
      </header>

      <section className={estilos.aviso} aria-label="Estado del pedido">
        <p>{estado.paraComprador}</p>
        {pedido.estado === "PENDIENTE_PAGO" && (
          <p>
            El pedido se reserva hasta las {horaDe(pedido.venceEn)}. Si no se paga hasta entonces, vence y
            hay que hacerlo de nuevo.
          </p>
        )}
        {whatsapp && (
          <a href={whatsapp} className="boton" target="_blank" rel="noopener noreferrer">
            Coordinar entrega por WhatsApp
          </a>
        )}
      </section>

      <section aria-labelledby="titulo-detalle">
        <h2 id="titulo-detalle" className={estilos.subtitulo}>
          Detalle
        </h2>
        <ul className={estilos.items}>
          {pedido.items.map((item) => (
            <li key={item.productoId} className={estilos.item}>
              <span>
                {item.nombreProducto} {item.mililitros} ml
                <span className={estilos.cantidad}>
                  {" "}
                  × {item.cantidad} · {formatearPrecio(item.precioUnitario)} c/u
                </span>
              </span>
              <span className={estilos.subtotal}>{formatearPrecio(item.subtotal)}</span>
            </li>
          ))}
        </ul>
        <p className={estilos.total}>
          <span>Total</span>
          <span>{formatearPrecio(pedido.total)}</span>
        </p>
        <p className={estilos.entrega}>{ENTREGAS[pedido.tipoEntrega]}. El envío se coordina aparte.</p>
      </section>
    </main>
  );
}
