"use client";

import { useState } from "react";
import CampoTexto from "./CampoTexto";
import estilos from "./FormularioRecurso.module.css";

const AYUDA_DESCRIPCION = "Opcional. Se muestra en la página pública y como descripción en Google.";

// Formulario de los recursos simples del panel: { nombre } (marcas, tipos) o { nombre, descripcion } (categorías).
// Sirve para agregar y para editar en la lista. alGuardar(datos) hace la llamada a la API.
// Igual que el login, no valida por su cuenta (noValidate): el backend decide y manda el mensaje (D-035).
// Un error de campo (errores.nombre, errores.descripcion) va debajo de su campo; uno general
// (409 de nombre repetido, sin conexión) va en un aviso del formulario.
export default function FormularioRecurso({
  etiqueta,
  valoresIniciales = { nombre: "", descripcion: "" },
  largoNombre,
  conDescripcion = false,
  largoDescripcion,
  textoBoton,
  alGuardar,
  alCancelar,
  limpiarAlGuardar = false,
  enfocar = false,
}) {
  const [nombre, setNombre] = useState(valoresIniciales.nombre);
  const [descripcion, setDescripcion] = useState(valoresIniciales.descripcion ?? "");
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState(null);

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setError(null);
    try {
      await alGuardar(conDescripcion ? { nombre, descripcion } : { nombre });
      if (limpiarAlGuardar) {
        setNombre("");
        setDescripcion("");
      }
    } catch (e) {
      setError(e);
    } finally {
      setEnviando(false);
    }
  }

  const errores = error?.errores ?? {};
  const errorGeneral = error && Object.keys(errores).length === 0 ? error.message : null;

  return (
    <form
      onSubmit={enviar}
      noValidate
      className={`${estilos.formulario} ${conDescripcion ? "" : estilos.enLinea}`}
    >
      <CampoTexto
        etiqueta={etiqueta}
        value={nombre}
        onChange={(e) => setNombre(e.target.value)}
        maxLength={largoNombre}
        error={errores.nombre}
        autoComplete="off"
        autoFocus={enfocar}
      />
      {conDescripcion && (
        <CampoTexto
          etiqueta="Descripción"
          multilinea
          value={descripcion}
          onChange={(e) => setDescripcion(e.target.value)}
          maxLength={largoDescripcion}
          ayuda={AYUDA_DESCRIPCION}
          error={errores.descripcion}
        />
      )}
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
      {errorGeneral && (
        <p role="alert" className={estilos.error}>
          {errorGeneral}
        </p>
      )}
    </form>
  );
}
