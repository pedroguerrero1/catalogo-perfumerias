"use client";

import { useState } from "react";
import CampoTexto from "./CampoTexto";
import estilos from "./FormularioNombre.module.css";

// Formulario de un solo campo "nombre": sirve para agregar ("Nueva marca") y para renombrar en la lista.
// alGuardar(nombre) hace la llamada a la API; si falla, el error se muestra debajo del campo.
// Como es el único campo, todo error es de él: el de validación (errores.nombre, D-023),
// el 409 de nombre repetido o el de conexión.
// Igual que el login, no valida por su cuenta (noValidate): el backend es el que decide y
// manda el mensaje. maxLength solo evita escribir de más.
export default function FormularioNombre({
  etiqueta,
  valorInicial = "",
  largoMaximo,
  textoBoton,
  alGuardar,
  alCancelar,
  limpiarAlGuardar = false,
  enfocar = false,
}) {
  const [nombre, setNombre] = useState(valorInicial);
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState(null);

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setError(null);
    try {
      await alGuardar(nombre);
      if (limpiarAlGuardar) {
        setNombre("");
      }
    } catch (e) {
      setError(e.errores?.nombre ?? e.message);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <form onSubmit={enviar} noValidate className={estilos.formulario}>
      <CampoTexto
        etiqueta={etiqueta}
        value={nombre}
        onChange={(e) => setNombre(e.target.value)}
        maxLength={largoMaximo}
        error={error}
        autoComplete="off"
        autoFocus={enfocar}
      />
      <div className={estilos.acciones}>
        <button type="submit" disabled={enviando} className="boton">
          {enviando ? "Guardando…" : textoBoton}
        </button>
        {alCancelar && (
          <button type="button" onClick={alCancelar} disabled={enviando} className="boton boton-secundario">
            Cancelar
          </button>
        )}
      </div>
    </form>
  );
}
