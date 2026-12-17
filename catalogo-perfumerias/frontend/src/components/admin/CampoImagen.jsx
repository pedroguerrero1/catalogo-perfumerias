"use client";

import { useId, useState } from "react";
import { useSesion } from "@/context/SesionContext";
import { quitarImagen, subirImagen, TAMANIO_MAXIMO_IMAGEN, TIPOS_IMAGEN } from "@/services/imagenesPanelService";
import { fotoCuadrada, logoParaEncabezado } from "@/utils/imagenes";
import estilos from "./CampoImagen.module.css";

const VISTA_PREVIA = {
  cuadrada: (url) => fotoCuadrada(url, [320]).src, // se muestra a 160 px: el doble para pantallas densas
  logo: (url) => logoParaEncabezado(url, 80),
};

// Foto de un producto o logo de la perfumería (D-003). Se guarda apenas se elige el archivo, sin el botón
// "Guardar" del formulario: es otro endpoint (multipart) y la imagen ya queda subida en Cloudinary.
//
// - urlInicial: la que vino con el recurso. campoUrl: dónde viene la nueva en la respuesta (imagenUrl o logoUrl).
// - El tamaño se revisa acá solo para no esperar una subida que el backend va a rechazar con 413;
//   el formato y el resto los decide el backend (400), igual que si Cloudinary falla (502).
export default function CampoImagen({ etiqueta, urlInicial, ruta, campoUrl, forma = "cuadrada", ayuda }) {
  const { llamarApiConSesion } = useSesion();
  const id = useId();
  const [url, setUrl] = useState(urlInicial);
  const [ocupado, setOcupado] = useState(null); // "subiendo" | "quitando" | null
  const [aviso, setAviso] = useState(null); // { tipo: "exito" | "error", texto }

  async function ejecutar(estado, llamada, textoExito) {
    setAviso(null);
    setOcupado(estado);
    try {
      const actualizado = await llamada();
      setUrl(actualizado[campoUrl]);
      setAviso({ tipo: "exito", texto: textoExito });
    } catch (e) {
      setAviso({ tipo: "error", texto: e.message });
    } finally {
      setOcupado(null);
    }
  }

  async function alElegir(evento) {
    const archivo = evento.target.files[0];
    // Se vacía el input: así elegir el mismo archivo otra vez (después de un error) vuelve a disparar el cambio.
    evento.target.value = "";
    if (!archivo) {
      return;
    }
    if (archivo.size > TAMANIO_MAXIMO_IMAGEN) {
      setAviso({ tipo: "error", texto: "La imagen no puede superar los 5 MB" });
      return;
    }
    await ejecutar("subiendo", () => subirImagen(llamarApiConSesion, ruta, archivo), "Imagen guardada.");
  }

  async function alQuitar() {
    if (!window.confirm(`¿Quitar ${etiqueta.toLowerCase()}? Para volver a tenerla hay que subirla de nuevo.`)) {
      return;
    }
    await ejecutar("quitando", () => quitarImagen(llamarApiConSesion, ruta), "Imagen quitada.");
  }

  return (
    <fieldset className={estilos.campo} aria-busy={ocupado !== null}>
      <legend>{etiqueta}</legend>
      <div className={estilos.contenido}>
        <div className={`${estilos.vistaPrevia} ${estilos[forma]}`}>
          {url ? (
            // <img> y no next/image: Cloudinary ya la achica (D-037).
            // eslint-disable-next-line @next/next/no-img-element
            <img src={VISTA_PREVIA[forma](url)} alt={`${etiqueta} actual`} />
          ) : (
            <span>Sin imagen</span>
          )}
        </div>

        <div className={estilos.acciones}>
          <label htmlFor={id} className={`boton ${estilos.elegir}`} aria-disabled={ocupado !== null}>
            {ocupado === "subiendo" ? "Subiendo…" : url ? "Cambiar imagen" : "Subir imagen"}
          </label>
          <input
            id={id}
            type="file"
            accept={TIPOS_IMAGEN}
            onChange={alElegir}
            disabled={ocupado !== null}
            className={estilos.archivo}
          />
          {url && (
            <button type="button" onClick={alQuitar} disabled={ocupado !== null} className="boton boton-secundario">
              {ocupado === "quitando" ? "Quitando…" : "Quitar"}
            </button>
          )}
          <p className={estilos.ayuda}>{ayuda ?? "JPG, PNG o WEBP de hasta 5 MB. Se guarda al elegirla."}</p>
        </div>
      </div>

      <p role="status" className={estilos.exito}>
        {aviso?.tipo === "exito" ? aviso.texto : ""}
      </p>
      {aviso?.tipo === "error" && (
        <p role="alert" className={estilos.error}>
          {aviso.texto}
        </p>
      )}
    </fieldset>
  );
}
