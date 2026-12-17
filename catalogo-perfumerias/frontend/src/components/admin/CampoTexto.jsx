import { useId } from "react";
import estilos from "./CampoTexto.module.css";

// Campo de formulario del panel: etiqueta, input (o textarea con multilinea), texto de ayuda opcional
// y el error de ese campo que manda el backend (errores.campo de D-023).
// aria-invalid y aria-describedby hacen que el lector de pantalla lea la ayuda y el error al llegar al campo.
// El resto de las props van directo al <input> o <textarea>.
export default function CampoTexto({ etiqueta, error, ayuda, multilinea = false, ...propsInput }) {
  const id = useId();
  const idAyuda = `${id}-ayuda`;
  const idError = `${id}-error`;
  const describidoPor = [ayuda && idAyuda, error && idError].filter(Boolean).join(" ") || undefined;
  const Control = multilinea ? "textarea" : "input";

  return (
    <div className={estilos.campo}>
      <label htmlFor={id}>{etiqueta}</label>
      <Control
        id={id}
        className={`${estilos.entrada} ${multilinea ? estilos.multilinea : ""}`}
        aria-invalid={error ? true : undefined}
        aria-describedby={describidoPor}
        {...propsInput}
      />
      {ayuda && (
        <p id={idAyuda} className={estilos.ayuda}>
          {ayuda}
        </p>
      )}
      {error && (
        <p id={idError} className={estilos.error}>
          {error}
        </p>
      )}
    </div>
  );
}
