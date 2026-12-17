import { useId } from "react";
import { colorPrincipalValido } from "@/utils/colores";
import estilos from "./CampoTexto.module.css";
import propios from "./CampoColor.module.css";

// Color opcional en formato #RRGGBB: un campo de texto más el selector de color del navegador.
// Solo con <input type="color"> no se puede dejar vacío (siempre tiene un valor), y el color es opcional.
// Los dos controles muestran el mismo valor: elegir en el selector escribe el texto.
// Vacío o inválido, el selector muestra el color de la plataforma, que es el que se usa en ese caso
// (utils/colores.js); si se guarda un formato inválido, el backend responde el mensaje.
export default function CampoColor({ etiqueta, value, onChange, alElegir, error, ayuda, name }) {
  const id = useId();
  const idAyuda = `${id}-ayuda`;
  const idError = `${id}-error`;
  const describidoPor = [ayuda && idAyuda, error && idError].filter(Boolean).join(" ") || undefined;

  return (
    <div className={estilos.campo}>
      <label htmlFor={id}>{etiqueta}</label>
      <div className={propios.fila}>
        <input
          id={id}
          name={name}
          value={value}
          onChange={onChange}
          maxLength={7}
          placeholder="#C9A227"
          autoComplete="off"
          spellCheck={false}
          className={`${estilos.entrada} ${propios.texto}`}
          aria-invalid={error ? true : undefined}
          aria-describedby={describidoPor}
        />
        <input
          type="color"
          value={colorPrincipalValido(value).toLowerCase()}
          onChange={(evento) => alElegir(evento.target.value.toUpperCase())}
          aria-label={`Elegir ${etiqueta.toLowerCase()}`}
          className={propios.selector}
        />
      </div>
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
