"use client";

import PaginaMensaje from "@/components/PaginaMensaje";

// Se muestra cuando una página falla por algo que no es "no existe": backend caído, error 500.
// Tiene que ser un componente cliente: el botón llama a retry(), que vuelve a pedir la página al servidor.
// Next nunca manda al navegador el mensaje de un error del servidor, así que no se filtran detalles.
export default function ErrorPagina({ retry }) {
  return (
    <PaginaMensaje
      titulo="Algo salió mal"
      accion={
        <button type="button" className="boton" onClick={() => retry()}>
          Reintentar
        </button>
      }
    >
      No pudimos cargar esta página. Probá de nuevo en unos minutos.
    </PaginaMensaje>
  );
}
