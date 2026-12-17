"use client";

import { useDatosPanel } from "@/hooks/useDatosPanel";
import estilos from "./InicioPanel.module.css";

// Muestra de qué perfumería es el panel. La perfumería sale del usuario del token, nunca del frontend.
export default function InicioPanel() {
  const { datos: perfumeria, error } = useDatosPanel("/api/admin/perfumeria");

  return (
    <main className={`contenedor ${estilos.inicio}`}>
      <h1>Panel de administración</h1>
      {perfumeria && <p className={estilos.perfumeria}>{perfumeria.nombre}</p>}
      {error && (
        <p role="alert" className={estilos.error}>
          {error.message}
        </p>
      )}
    </main>
  );
}
