"use client";

import { useState } from "react";
import { useSesion } from "@/context/SesionContext";
import { useDatosPanel } from "@/hooks/useDatosPanel";
import FormularioMercadoPago from "./FormularioMercadoPago";
import estilos from "./CredencialesMercadoPago.module.css";

const RUTA_API = "/api/admin/mercadopago";

// Qué significa para el catálogo el estado guardado (D-036): sin credenciales activas no se vende online.
function textoEstado({ configurado, modo, activo }) {
  if (!configurado) {
    return "Todavía no cargaste las credenciales. El catálogo funciona como vitrina: sin botones de compra.";
  }
  if (!activo) {
    return "Las credenciales están cargadas pero desactivadas. El catálogo no muestra los botones de compra.";
  }
  if (modo === "PRUEBA") {
    return "Activo en modo prueba: el catálogo muestra los botones de compra, pero los pagos no son reales.";
  }
  return "Activo en modo producción: el catálogo vende y los pagos se acreditan en tu cuenta de Mercado Pago.";
}

// Pantalla de Mercado Pago (D-018): carga el estado de las credenciales de la perfumería del usuario y las guarda.
// El backend nunca devuelve el token ni el secreto, así que esta pantalla tampoco los tiene: solo si están cargados.
export default function CredencialesMercadoPago() {
  const { llamarApiConSesion } = useSesion();
  const { datos: estado, error, recargar } = useDatosPanel(RUTA_API);
  const [guardado, setGuardado] = useState(false);
  // Cambia en cada guardado: el formulario se vuelve a armar y los campos del token y el secreto quedan vacíos,
  // así no quedan escritos en la pantalla después de guardarlos.
  const [guardados, setGuardados] = useState(0);

  // Los errores se dejan pasar: FormularioMercadoPago los muestra en sus campos.
  async function guardar(valores) {
    setGuardado(false);
    await llamarApiConSesion(RUTA_API, { metodo: "PUT", cuerpo: valores });
    setGuardado(true);
    setGuardados((anterior) => anterior + 1);
    recargar();
  }

  return (
    <main className={`contenedor ${estilos.pagina}`}>
      <h1>Mercado Pago</h1>
      <p className={estilos.suave}>
        Los pagos del catálogo se cobran en tu cuenta de Mercado Pago. Las credenciales se guardan cifradas y no se
        vuelven a mostrar.
      </p>

      <p role="status" className={estilos.exito}>
        {guardado ? "Cambios guardados." : ""}
      </p>
      {error && (
        <p role="alert" className={estilos.error}>
          {error.message}
        </p>
      )}
      {!estado && !error && <p className={estilos.suave}>Cargando…</p>}

      {estado && (
        <>
          <p className={estilos.estado}>{textoEstado(estado)}</p>
          <FormularioMercadoPago key={guardados} estado={estado} alGuardar={guardar} />
        </>
      )}
    </main>
  );
}
