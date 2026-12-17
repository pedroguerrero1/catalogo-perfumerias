"use client";

import { useState } from "react";

// Estado de un formulario del panel: valores, envío y errores del backend (D-035).
// valoresIniciales: objeto (o función que lo devuelve) con un texto por campo.
// alGuardar(valores) hace la llamada a la API; si falla, el error queda guardado:
// - campo(nombre) devuelve las props de CampoTexto / CampoSelect: name, value, onChange y su error (errores.campo, D-023).
// - errorGeneral: el mensaje cuando el error no es de un campo (sin conexión, 404, 409).
// Sin validación propia: el backend decide y manda el mensaje.
export function useFormularioPanel(valoresIniciales, alGuardar) {
  const [valores, setValores] = useState(valoresIniciales);
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState(null);

  const errores = error?.errores ?? {};
  const errorGeneral = error && Object.keys(errores).length === 0 ? error.message : null;

  function campo(nombre) {
    return {
      name: nombre,
      value: valores[nombre],
      onChange: (evento) => setValores((anteriores) => ({ ...anteriores, [nombre]: evento.target.value })),
      error: errores[nombre],
    };
  }

  // Para cambiar un valor desde otro control (ej.: el selector de color).
  function cambiarValor(nombre, valor) {
    setValores((anteriores) => ({ ...anteriores, [nombre]: valor }));
  }

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setError(null);
    try {
      await alGuardar(valores);
    } catch (e) {
      setError(e);
    } finally {
      setEnviando(false);
    }
  }

  return { valores, campo, cambiarValor, enviar, enviando, errorGeneral };
}
