"use client";

import { useFormularioPanel } from "@/hooks/useFormularioPanel";
import CampoColor from "./CampoColor";
import CampoSelect from "./CampoSelect";
import CampoTexto from "./CampoTexto";
import estilos from "./FormularioPanel.module.css";

const COMPORTAMIENTOS_SIN_STOCK = [
  { valor: "DESHABILITAR_BOTON", texto: "Mostrar el botón deshabilitado" },
  { valor: "MOSTRAR_BOTON", texto: "Dejar el botón activo para consultar por la reposición" },
];

const CAMPOS = [
  "nombre",
  "descripcion",
  "colorPrincipal",
  "whatsapp",
  "instagram",
  "direccion",
  "emailContacto",
  "comportamientoSinStock",
  "seoTitulo",
  "seoDescripcion",
];

// Configuración de la API → valores del formulario: null pasa a "".
// Al guardar se mandan los textos tal cual: el backend guarda "" como null (Textos.opcional).
function valoresDeConfiguracion(configuracion) {
  return Object.fromEntries(CAMPOS.map((campo) => [campo, configuracion[campo] ?? ""]));
}

// Formulario de la configuración de la perfumería (PerfumeriaConfiguracionRequestDTO).
// No trae slug (fijo, D-004) ni logo (Etapa 11). Los largos son los de modelo-datos.md.
export default function FormularioConfiguracion({ configuracion, alGuardar }) {
  const { campo, cambiarValor, enviar, enviando, errorGeneral } = useFormularioPanel(
    () => valoresDeConfiguracion(configuracion),
    alGuardar,
  );

  return (
    <form onSubmit={enviar} noValidate className={estilos.formulario}>
      <fieldset className={estilos.grupo}>
        <legend>Perfumería</legend>
        <CampoTexto etiqueta="Nombre" maxLength={100} autoComplete="organization" {...campo("nombre")} />
        <CampoColor
          etiqueta="Color principal"
          alElegir={(color) => cambiarValor("colorPrincipal", color)}
          ayuda="Formato #RRGGBB. Se usa en botones y detalles del catálogo; vacío usa el de la plataforma."
          {...campo("colorPrincipal")}
        />
        <div className={estilos.ancho}>
          <CampoTexto
            etiqueta="Descripción"
            multilinea
            maxLength={1000}
            ayuda="Se muestra en el inicio del catálogo."
            {...campo("descripcion")}
          />
        </div>
      </fieldset>

      <fieldset className={estilos.grupo}>
        <legend>Contacto</legend>
        <CampoTexto
          etiqueta="WhatsApp"
          inputMode="numeric"
          maxLength={15}
          autoComplete="off"
          ayuda="Solo números, con código de país y de área, sin el 0 ni el 15 (ej.: 5491122334455)."
          {...campo("whatsapp")}
        />
        <CampoTexto
          etiqueta="Instagram"
          maxLength={30}
          autoComplete="off"
          ayuda="Solo el usuario, sin @ ni el enlace."
          {...campo("instagram")}
        />
        <CampoTexto etiqueta="Dirección" maxLength={255} autoComplete="street-address" {...campo("direccion")} />
        <CampoTexto
          etiqueta="Email de contacto"
          type="email"
          maxLength={150}
          autoComplete="email"
          {...campo("emailContacto")}
        />
      </fieldset>

      <fieldset className={estilos.grupo}>
        <legend>Catálogo y Google</legend>
        <div className={estilos.ancho}>
          <CampoSelect
            etiqueta="Productos sin stock"
            opciones={COMPORTAMIENTOS_SIN_STOCK}
            textoVacio="Elegí qué hacer con el botón de WhatsApp"
            ayuda="Qué pasa con el botón de WhatsApp de un producto sin stock."
            {...campo("comportamientoSinStock")}
          />
        </div>
        <div className={estilos.ancho}>
          <CampoTexto
            etiqueta="Título en Google"
            maxLength={70}
            ayuda="Hasta 70 caracteres. Si lo dejás vacío se usa el nombre."
            {...campo("seoTitulo")}
          />
        </div>
        <div className={estilos.ancho}>
          <CampoTexto
            etiqueta="Descripción en Google"
            multilinea
            maxLength={160}
            ayuda="Hasta 160 caracteres. Si la dejás vacía se usa la descripción."
            {...campo("seoDescripcion")}
          />
        </div>
      </fieldset>

      {errorGeneral && (
        <p role="alert" className={estilos.error}>
          {errorGeneral}
        </p>
      )}

      <div>
        <button type="submit" disabled={enviando} className="boton">
          {enviando ? "Guardando…" : "Guardar cambios"}
        </button>
      </div>
    </form>
  );
}
