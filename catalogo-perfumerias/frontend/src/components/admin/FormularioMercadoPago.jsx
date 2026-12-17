"use client";

import { useFormularioPanel } from "@/hooks/useFormularioPanel";
import CampoSelect from "./CampoSelect";
import CampoTexto from "./CampoTexto";
import estilosPanel from "./FormularioPanel.module.css";
import estilos from "./CredencialesMercadoPago.module.css";

const MODOS = [
  { valor: "PRUEBA", texto: "Prueba (pagos de mentira, con usuarios de prueba)" },
  { valor: "PRODUCCION", texto: "Producción (pagos reales)" },
];

// Formulario de CredencialesMercadoPagoRequestDTO. El token y el secreto arrancan siempre vacíos:
// el backend no los devuelve. Vacíos al guardar significan "dejar los que están" (la primera vez son obligatorios).
// autoComplete="new-password": que el navegador no ofrezca guardarlos ni complete la contraseña del login.
export default function FormularioMercadoPago({ estado, alGuardar }) {
  const { valores, campo, cambiarValor, enviar, enviando, errorGeneral } = useFormularioPanel(
    () => ({ accessToken: "", webhookSecret: "", modo: estado.modo ?? "", activo: estado.activo }),
    // El select manda "" si no se eligió: el backend responde "El modo es obligatorio" en el campo.
    (valores) => alGuardar({ ...valores, modo: valores.modo || null }),
  );
  const ayudaGuardado = estado.configurado ? " Ya hay uno guardado: dejalo vacío para no cambiarlo." : "";

  return (
    <form onSubmit={enviar} noValidate className={estilosPanel.formulario}>
      <fieldset className={estilosPanel.grupo}>
        <legend>Credenciales</legend>
        <div className={estilosPanel.ancho}>
          <CampoTexto
            etiqueta="Access token"
            type="password"
            maxLength={300}
            autoComplete="new-password"
            spellCheck={false}
            ayuda={`En Mercado Pago Developers: tu aplicación → Credenciales.${ayudaGuardado}`}
            {...campo("accessToken")}
          />
        </div>
        <div className={estilosPanel.ancho}>
          <CampoTexto
            etiqueta="Secreto del webhook"
            type="password"
            maxLength={300}
            autoComplete="new-password"
            spellCheck={false}
            ayuda={`En Mercado Pago Developers: tu aplicación → Webhooks → clave secreta.${ayudaGuardado}`}
            {...campo("webhookSecret")}
          />
        </div>
        <CampoSelect
          etiqueta="Modo"
          opciones={MODOS}
          ayuda="Tiene que coincidir con las credenciales: las de prueba solo funcionan en modo prueba."
          {...campo("modo")}
        />
        <label className={estilos.casilla}>
          <input
            type="checkbox"
            name="activo"
            checked={valores.activo}
            onChange={(evento) => cambiarValor("activo", evento.target.checked)}
          />
          Activar los pagos en el catálogo
        </label>
      </fieldset>

      {errorGeneral && (
        <p role="alert" className={estilosPanel.error}>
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
