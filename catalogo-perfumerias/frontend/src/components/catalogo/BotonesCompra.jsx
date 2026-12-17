"use client";

import { useState } from "react";
import Link from "next/link";
import { useCarrito } from "@/hooks/useCarrito";
import estilos from "./BotonesCompra.module.css";

// Los llamados a comprar de un producto (D-036). En el detalle van los dos:
// - "Comprar": lo agrega y lleva al carrito, donde se confirma el pedido. Es un enlace (lleva a otra página):
//   el onClick agrega el producto y después Link navega.
// - "Agregar al carrito": lo agrega y deja seguir mirando, con un aviso y un enlace al carrito.
// En la tarjeta de la grilla (soloAgregar) va solo el segundo: dos botones no entran cómodos en una tarjeta
// de celular, y "Comprar" está a un toque, en el detalle.
//
// Un producto sin stock no muestra botones: ya dice "Sin stock" y no se puede comprar (spec.md, Stock).
// Es comodidad para el comprador: si igual llegara al backend un producto sin stock, el pedido responde 409.
// Sin Mercado Pago cargado y activo (pagosHabilitados de la perfumería) tampoco: el catálogo es una vitrina (D-036).
// pagosHabilitados no tiene valor por defecto a propósito: si una página se olvida de pasarlo, no se vende.
export default function BotonesCompra({ producto, slugPerfumeria, pagosHabilitados, soloAgregar = false }) {
  const { agregar } = useCarrito(slugPerfumeria);
  const [agregado, setAgregado] = useState(false);

  if (!pagosHabilitados || !producto.disponible) {
    return null;
  }

  const rutaCarrito = `/${slugPerfumeria}/carrito`;

  function agregarAlCarrito() {
    agregar(producto);
    setAgregado(true);
  }

  return (
    <div className={`${estilos.botones} ${soloAgregar ? estilos.compactos : ""}`}>
      {!soloAgregar && (
        <Link href={rutaCarrito} className="boton" onClick={() => agregar(producto)}>
          Comprar
        </Link>
      )}
      <button type="button" className="boton boton-secundario" onClick={agregarAlCarrito}>
        Agregar al carrito
      </button>
      {/* role="status": el lector de pantalla anuncia el aviso sin mover el foco. */}
      <p role="status" className={estilos.aviso}>
        {agregado && (
          <>
            Agregado. <Link href={rutaCarrito}>Ver carrito</Link>
          </>
        )}
      </p>
    </div>
  );
}
