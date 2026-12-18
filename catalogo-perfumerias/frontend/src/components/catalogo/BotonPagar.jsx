"use client";

import { useState } from "react";
import { iniciarPago } from "@/services/pedidoPublicoService";
import { irAFuera } from "@/utils/navegacion";
import estilos from "./BotonPagar.module.css";

// El backend dice por qué no se pudo: 409 si el pedido ya no espera pago, 502 si Mercado Pago falló.
function mensajeDeError(error) {
  if (error.status === 409) {
    return "Este pedido ya no se puede pagar. Actualizá la página para ver su estado.";
  }
  return error.message;
}

// "Pagar con Mercado Pago" en la página de un pedido pendiente: pide la URL de Checkout Pro al backend
// y lleva al comprador ahí (D-038). Sirve para reintentar si el pago falló o si se cerró Mercado Pago.
// Volver de Mercado Pago no confirma nada: el pedido pasa a pagado solo por el webhook.
export default function BotonPagar({ slugPerfumeria, codigo }) {
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState(null);

  async function pagar() {
    setEnviando(true);
    setError(null);
    try {
      const { urlPago } = await iniciarPago(slugPerfumeria, codigo);
      // Sigue "enviando" mientras el navegador sale hacia Mercado Pago.
      irAFuera(urlPago);
    } catch (e) {
      setError(mensajeDeError(e));
      setEnviando(false);
    }
  }

  return (
    <div className={estilos.pagar}>
      <button type="button" className="boton" onClick={pagar} disabled={enviando}>
        {enviando ? "Abriendo Mercado Pago…" : "Pagar con Mercado Pago"}
      </button>
      {error && (
        <p role="alert" className={estilos.error}>
          {error}
        </p>
      )}
    </div>
  );
}
