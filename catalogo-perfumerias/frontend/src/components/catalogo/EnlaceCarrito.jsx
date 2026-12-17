"use client";

import Link from "next/link";
import { useCarrito } from "@/hooks/useCarrito";
import estilos from "./EnlaceCarrito.module.css";

// Enlace al carrito en el encabezado, con las unidades que lleva. Es lo único del encabezado que corre en el
// navegador: el carrito está en localStorage. En el HTML del servidor sale sin número, y el número aparece
// apenas se lee el carrito.
export default function EnlaceCarrito({ slugPerfumeria }) {
  const { unidades } = useCarrito(slugPerfumeria);
  const descripcion = unidades === 1 ? "1 producto" : `${unidades} productos`;

  return (
    <Link
      href={`/${slugPerfumeria}/carrito`}
      className={estilos.enlace}
      aria-label={unidades > 0 ? `Carrito, ${descripcion}` : "Carrito"}
    >
      Carrito
      {unidades > 0 && (
        <span className={estilos.contador} aria-hidden="true">
          {unidades}
        </span>
      )}
    </Link>
  );
}
