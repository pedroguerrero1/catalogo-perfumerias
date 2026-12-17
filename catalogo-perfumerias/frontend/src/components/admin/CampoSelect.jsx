import { useId } from "react";
import estilos from "./CampoTexto.module.css";

// Como CampoTexto, pero con un <select>: etiqueta, opciones y el error del campo (errores.campo, D-023).
// opciones: [{ valor, texto }]. La primera opción vacía ("Elegí…") obliga a elegir a conciencia:
// si se manda vacía, el backend responde que el campo es obligatorio.
export default function CampoSelect({ etiqueta, opciones, error, ayuda, textoVacio = "Elegí una opción", ...propsSelect }) {
  const id = useId();
  const idAyuda = `${id}-ayuda`;
  const idError = `${id}-error`;
  const describidoPor = [ayuda && idAyuda, error && idError].filter(Boolean).join(" ") || undefined;

  return (
    <div className={estilos.campo}>
      <label htmlFor={id}>{etiqueta}</label>
      <select
        id={id}
        className={estilos.entrada}
        aria-invalid={error ? true : undefined}
        aria-describedby={describidoPor}
        {...propsSelect}
      >
        <option value="">{textoVacio}</option>
        {opciones.map(({ valor, texto }) => (
          <option key={valor} value={valor}>
            {texto}
          </option>
        ))}
      </select>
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
