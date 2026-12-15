"use client";

import { useEffect, useState } from "react";
import { useSesion } from "@/context/SesionContext";

// Muestra de qué perfumería es el panel. La perfumería sale del usuario del token, nunca del frontend.
export default function InicioPanel() {
  const { llamarApiConSesion } = useSesion();
  const [perfumeria, setPerfumeria] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    let vigente = true;
    llamarApiConSesion("/api/admin/perfumeria")
      .then((datos) => vigente && setPerfumeria(datos))
      .catch((e) => vigente && setError(e.message));
    // Si el componente se desmonta antes de la respuesta (ej.: cerró sesión), no se actualiza nada.
    return () => {
      vigente = false;
    };
  }, [llamarApiConSesion]);

  return (
    <main>
      <h1>Panel de administración</h1>
      {perfumeria && <p>{perfumeria.nombre}</p>}
      {error && <p role="alert">{error}</p>}
    </main>
  );
}
