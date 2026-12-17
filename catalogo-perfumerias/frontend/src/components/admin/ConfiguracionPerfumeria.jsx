"use client";

import { useState } from "react";
import Link from "next/link";
import { useSesion } from "@/context/SesionContext";
import { useDatosPanel } from "@/hooks/useDatosPanel";
import { RUTA_LOGO } from "@/services/imagenesPanelService";
import CampoImagen from "./CampoImagen";
import FormularioConfiguracion from "./FormularioConfiguracion";
import estilos from "./ConfiguracionPerfumeria.module.css";

const RUTA_API = "/api/admin/perfumeria";

// Pantalla de configuración: carga la perfumería del usuario, guarda y avisa.
// La perfumería sale del token en el backend (D-021): esta pantalla nunca manda cuál es.
export default function ConfiguracionPerfumeria() {
  const { llamarApiConSesion } = useSesion();
  const { datos: configuracion, error, recargar } = useDatosPanel(RUTA_API);
  const [guardado, setGuardado] = useState(false);

  // Los errores se dejan pasar: FormularioConfiguracion los muestra en sus campos.
  async function guardar(valores) {
    setGuardado(false);
    await llamarApiConSesion(RUTA_API, { metodo: "PUT", cuerpo: valores });
    setGuardado(true);
    // Vuelve a pedirla para que el título y el enlace al catálogo muestren lo guardado.
    recargar();
  }

  return (
    <main className={`contenedor ${estilos.pagina}`}>
      <h1>Configuración</h1>
      {configuracion && (
        <p className={estilos.suave}>
          {configuracion.nombre} ·{" "}
          {/* El catálogo es público: se abre en otra pestaña para no perder lo que se está editando. */}
          <Link href={`/${configuracion.slug}`} target="_blank" rel="noopener">
            Ver catálogo
          </Link>
        </p>
      )}

      <p role="status" className={estilos.exito}>
        {guardado ? "Cambios guardados." : ""}
      </p>
      {error && (
        <p role="alert" className={estilos.error}>
          {error.message}
        </p>
      )}
      {!configuracion && !error && <p className={estilos.suave}>Cargando…</p>}

      {/* El logo se guarda solo, sin el botón del formulario. key: se arma una vez con lo cargado. */}
      {configuracion && (
        <CampoImagen
          key={`logo-${configuracion.id}`}
          etiqueta="Logo"
          urlInicial={configuracion.logoUrl}
          ruta={RUTA_LOGO}
          campoUrl="logoUrl"
          forma="logo"
          ayuda="JPG, PNG o WEBP de hasta 5 MB. Se guarda al elegirlo y aparece arriba del catálogo, junto al nombre."
        />
      )}

      {/* key: el formulario se arma una sola vez con los datos cargados; recargar no pisa lo que se está escribiendo. */}
      {configuracion && (
        <FormularioConfiguracion key={configuracion.id} configuracion={configuracion} alGuardar={guardar} />
      )}
    </main>
  );
}
