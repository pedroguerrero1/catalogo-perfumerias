"use client";

import Link from "next/link";
import { useCarrito } from "@/hooks/useCarrito";
import { calcularTotal, CANTIDAD_MAXIMA } from "@/utils/carrito";
import { formatearPrecio } from "@/utils/formato";
import FotoProducto from "./FotoProducto";
import estilos from "./Carrito.module.css";

// Contenido del carrito: productos, cantidades y total estimado. Corre en el navegador porque el carrito
// está en localStorage (D-016). El formulario para confirmar el pedido se suma debajo en la tarea 12.7.
export default function Carrito({ slugPerfumeria }) {
  const { items, cargando, total, cambiarCantidad, quitar } = useCarrito(slugPerfumeria);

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
    </div>
  );
}
