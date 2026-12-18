"use client";

import { useState } from "react";
// Mismo campo que los formularios del panel: etiqueta, error del backend y aria-* ya resueltos.
import CampoTexto from "@/components/admin/CampoTexto";
import { crearPedido } from "@/services/pedidoPublicoService";
import { ENTREGAS } from "@/utils/pedidos";
import estilos from "./FormularioPedido.module.css";

const VACIO = { compradorNombre: "", compradorEmail: "", compradorTelefono: "", tipoEntrega: "", direccionEntrega: "" };

// Mensaje general para lo que no es de un campo del formulario.
function mensajeGeneral(error) {
  // 404: un producto del carrito se ocultó o se borró desde que se agregó. El mensaje del backend
  // ("Producto con id 9 no encontrado") no le sirve al comprador.
  if (error.status === 404) {
    return "Un producto del carrito ya no está a la venta. Quitalo y volvé a intentar.";
  }
  // 400 en los items (cantidad, producto repetido): el primer mensaje. 409 (sin stock) y el resto: el del backend.
  const deItems = Object.entries(error.errores ?? {}).find(([campo]) => campo.startsWith("items"));
  return deItems ? deItems[1] : error.message;
}

// Datos del comprador para confirmar el carrito (D-016): compra sin cuenta. Las validaciones las hace el backend
// (D-023) y acá se muestran sus mensajes en cada campo. Al crearse el pedido avisa con onCreado(pedido),
// y el carrito lleva a pagar a Mercado Pago.
export default function FormularioPedido({ slugPerfumeria, items, onCreado }) {
  const [datos, setDatos] = useState(VACIO);
  const [errores, setErrores] = useState({});
  const [error, setError] = useState(null);
  const [enviando, setEnviando] = useState(false);

  function cambiar(campo) {
    return (evento) => setDatos((actuales) => ({ ...actuales, [campo]: evento.target.value }));
  }

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setErrores({});
    setError(null);
    try {
      // Sin elegir entrega se manda null: el backend responde "Elegí retiro o envío" en ese campo.
      const comprador = { ...datos, tipoEntrega: datos.tipoEntrega || null };
      onCreado(await crearPedido(slugPerfumeria, comprador, items));
    } catch (e) {
      setErrores(e.errores ?? {});
      const tieneErroresDeCampos = Object.keys(e.errores ?? {}).some((campo) => !campo.startsWith("items"));
      setError(tieneErroresDeCampos ? null : mensajeGeneral(e));
      setEnviando(false);
    }
  }

  return (
    <form onSubmit={enviar} noValidate className={estilos.formulario} aria-labelledby="titulo-datos">
      <h2 id="titulo-datos">Tus datos</h2>

      <CampoTexto
        etiqueta="Nombre y apellido"
        autoComplete="name"
        value={datos.compradorNombre}
        onChange={cambiar("compradorNombre")}
        error={errores.compradorNombre}
      />
      <CampoTexto
        etiqueta="Email"
        type="email"
        autoComplete="email"
        value={datos.compradorEmail}
        onChange={cambiar("compradorEmail")}
        error={errores.compradorEmail}
      />
      <CampoTexto
        etiqueta="Teléfono (WhatsApp)"
        type="tel"
        inputMode="numeric"
        autoComplete="tel"
        ayuda="Solo números, con código de área. Ej.: 1122334455"
        value={datos.compradorTelefono}
        onChange={cambiar("compradorTelefono")}
        error={errores.compradorTelefono}
      />

      <fieldset className={estilos.entrega} aria-describedby={errores.tipoEntrega ? "error-entrega" : undefined}>
        <legend>Entrega</legend>
        {Object.entries(ENTREGAS).map(([valor, nombre]) => (
          <label key={valor} className={estilos.opcion}>
            <input
              type="radio"
              name="tipoEntrega"
              value={valor}
              checked={datos.tipoEntrega === valor}
              onChange={cambiar("tipoEntrega")}
            />
            {nombre}
          </label>
        ))}
        {errores.tipoEntrega && (
          <p id="error-entrega" className={estilos.errorCampo}>
            {errores.tipoEntrega}
          </p>
        )}
      </fieldset>

      {/* La dirección solo con envío: con retiro el backend la descarta igual. */}
      {datos.tipoEntrega === "ENVIO" && (
        <CampoTexto
          etiqueta="Dirección de entrega"
          autoComplete="street-address"
          ayuda="El costo y el día del envío se coordinan por WhatsApp."
          value={datos.direccionEntrega}
          onChange={cambiar("direccionEntrega")}
          error={errores.direccionEntrega}
        />
      )}

      {error && (
        <p role="alert" className={estilos.error}>
          {error}
        </p>
      )}

      <button type="submit" disabled={enviando} className="boton">
        {enviando ? "Creando el pedido…" : "Continuar al pago"}
      </button>
    </form>
  );
}
