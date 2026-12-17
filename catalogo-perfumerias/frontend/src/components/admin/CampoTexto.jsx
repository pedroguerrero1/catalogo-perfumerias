import { useId } from "react";
import estilos from "./CampoTexto.module.css";

// Campo de formulario del panel: etiqueta, input y el error de ese campo que manda el backend
// (errores.campo de D-023). aria-invalid y aria-describedby hacen que el lector de pantalla
// lea el error al llegar al campo. El resto de las props van directo al <input>.
export default function CampoTexto({ etiqueta, error, ...propsInput }) {
  const id = useId();
  const idError = `${id}-error`;

  return (
    <div className={estilos.campo}>
      <label htmlFor={id}>{etiqueta}</label>
      <input
        id={id}
        className={estilos.entrada}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? idError : undefined}
        {...propsInput}
      />
      {error && (
        <p id={idError} className={estilos.error}>
          {error}
        </p>
      )}
    </div>
  );
}
