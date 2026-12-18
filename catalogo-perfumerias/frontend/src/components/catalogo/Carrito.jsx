"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useCarrito } from "@/hooks/useCarrito";
import { iniciarPago } from "@/services/pedidoPublicoService";
import { calcularTotal, CANTIDAD_MAXIMA } from "@/utils/carrito";
import { formatearPrecio } from "@/utils/formato";
import { irAFuera } from "@/utils/navegacion";
import FormularioPedido from "./FormularioPedido";
import FotoProducto from "./FotoProducto";
import estilos from "./Carrito.module.css";

// Contenido del carrito: productos, cantidades, total estimado y el formulario para confirmar el pedido.
// Corre en el navegador porque el carrito está en localStorage (D-016).
export default function Carrito({ slugPerfumeria }) {
  const { items, cargando, total, cambiarCantidad, quitar, vaciar } = useCarrito(slugPerfumeria);
  const router = useRouter();
  const [pedidoCreado, setPedidoCreado] = useState(null);

  // El pedido ya existe en el backend: el carrito se vacía y se va a pagar a Mercado Pago (D-038).
  // Si Mercado Pago no responde, el pedido sigue en pie: se abre su página, que avisa y tiene el botón para pagar.
  async function alCrearPedido(pedido) {
    setPedidoCreado(pedido);
    vaciar();
    try {
      const { urlPago } = await iniciarPago(slugPerfumeria, pedido.codigo);
      irAFuera(urlPago);
    } catch {
      router.push(`/${slugPerfumeria}/pedido/${pedido.codigo}?pago=error`);
    }
  }

  // Mientras navega: el carrito ya está vacío, pero no corresponde decir "Tu carrito está vacío".
  if (pedidoCreado) {
    return <p role="status">Pedido {pedidoCreado.codigo} creado. Abriendo Mercado Pago…</p>;
  }

  // En el servidor y en el primer render no se sabe qué hay: nada en lugar de un "carrito vacío" que parpadea.
  if (cargando) {
    return null;
  }

  if (items.length === 0) {
    return (
      <div className={estilos.vacio}>
        <p>Tu carrito está vacío.</p>
        <Link href={`/${slugPerfumeria}`} className="boton">
          Ver productos
        </Link>
      </div>
    );
  }

  return (
    <div className={estilos.carrito}>
      <ul className={estilos.items}>
        {items.map((item) => (
          <li key={item.productoId} className={estilos.item}>
            <div className={estilos.foto}>
              <FotoProducto
                producto={{ imagenUrl: item.imagenUrl, marca: { nombre: item.marca } }}
                alt=""
                anchos={[160]}
                sizes="5rem"
              />
            </div>
            <div className={estilos.datos}>
              <p className={estilos.marca}>{item.marca}</p>
              <Link href={`/${slugPerfumeria}/productos/${item.slug}`} className={estilos.nombre}>
                {item.nombre} {item.mililitros} ml
              </Link>
              <p className={estilos.precio}>{formatearPrecio(item.precio)} c/u</p>
            </div>
            <div className={estilos.acciones}>
              <div className={estilos.cantidad} role="group" aria-label={`Cantidad de ${item.nombre}`}>
                <button
                  type="button"
                  onClick={() => cambiarCantidad(item.productoId, item.cantidad - 1)}
                  disabled={item.cantidad <= 1}
                  aria-label="Quitar una unidad"
                >
                  −
                </button>
                <span aria-live="polite">{item.cantidad}</span>
                <button
                  type="button"
                  onClick={() => cambiarCantidad(item.productoId, item.cantidad + 1)}
                  disabled={item.cantidad >= CANTIDAD_MAXIMA}
                  aria-label="Sumar una unidad"
                >
                  +
                </button>
              </div>
              <p className={estilos.subtotal}>{formatearPrecio(calcularTotal([item]))}</p>
              <button type="button" className={estilos.quitar} onClick={() => quitar(item.productoId)}>
                Quitar
              </button>
            </div>
          </li>
        ))}
      </ul>

      <div className={estilos.resumen}>
        <p className={estilos.total}>
          <span>Total</span>
          <span>{formatearPrecio(total)}</span>
        </p>
        {/* El precio que vale es el de la base al crear el pedido (D-016): si cambió, el pedido muestra el nuevo. */}
        <p className={estilos.nota}>
          El envío se coordina por WhatsApp después de pagar. Los precios se confirman al crear el pedido.
        </p>
      </div>

      <FormularioPedido slugPerfumeria={slugPerfumeria} items={items} onCreado={alCrearPedido} />
    </div>
  );
}
