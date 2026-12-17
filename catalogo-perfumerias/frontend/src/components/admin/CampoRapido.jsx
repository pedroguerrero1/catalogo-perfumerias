"use client";

import { useId, useState } from "react";
import estilos from "./CampoRapido.module.css";

// Cambio rápido de un número desde la grilla de productos (stock o precio).
// "Guardar" aparece solo si el valor cambió; Enter guarda y Escape vuelve al valor guardado.
// alGuardar(valor) llama a la API y devuelve el producto actualizado; campo es su nombre en la
// respuesta ("stock", "precio") y en los errores de validación del backend (errores.campo, D-023).
// Sin validación propia: un valor vacío o inválido va como null y el backend responde con su mensaje.
export default function CampoRapido({ etiqueta, campo, valorInicial, paso = 1, alGuardar }) {
  const idError = useId();
  // Último valor guardado: arranca con el de la API y se actualiza con cada guardado.
  const [guardadoEn, setGuardadoEn] = useState(String(valorInicial));
  const [valor, setValor] = useState(String(valorInicial));
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState(null);
  const [guardado, setGuardado] = useState(false);

  const cambiado = valor !== guardadoEn;

  async function enviar(evento) {
    evento.preventDefault();
    if (!cambiado) {
      return;
    }
    setEnviando(true);
    setError(null);
    try {
      // type="number" da "" si está vacío o no es un número: se manda null y el backend dice que es obligatorio.
      const actualizado = await alGuardar(valor === "" ? null : Number(valor));
      // El backend puede normalizar el valor (ej.: "1500.50" → 1500.5): se muestra el guardado.
      const nuevo = String(actualizado[campo]);
      setGuardadoEn(nuevo);
      setValor(nuevo);
      setGuardado(true);
    } catch (e) {
      setError(e.errores?.[campo] ?? e.message);
    } finally {
      setEnviando(false);
    }
  }

  function cambiar(evento) {
    setValor(evento.target.value);
    setGuardado(false);
  }

  function deshacerConEscape(evento) {
    if (evento.key === "Escape") {
      setValor(guardadoEn);
      setError(null);
    }
  }

  return (
    <form onSubmit={enviar} noValidate className={estilos.formulario}>
      <div className={estilos.fila}>
        <input
          type="number"
          inputMode={paso === 1 ? "numeric" : "decimal"}
          min="0"
          step={paso}
          value={valor}
          onChange={cambiar}
          onKeyDown={deshacerConEscape}
          aria-label={etiqueta}
          aria-invalid={error ? true : undefined}
          aria-describedby={error ? idError : undefined}
          className={estilos.entrada}
        />
        {(cambiado || enviando) && (
          <button type="submit" disabled={enviando} aria-label={`Guardar ${etiqueta}`} className={estilos.guardar}>
            {enviando ? "…" : "Guardar"}
          </button>
        )}
      </div>
      {/* Siempre en la página, para que el lector de pantalla anuncie "Guardado" cuando aparece. */}
      <span role="status" className={estilos.guardado}>
        {guardado && !cambiado ? "Guardado" : ""}
      </span>
      {error && (
        <span id={idError} className={estilos.error}>
          {error}
        </span>
      )}
    </form>
  );
}
