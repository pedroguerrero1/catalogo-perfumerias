"use client";

// Se muestra cuando una página falla por algo que no es "no existe": backend caído, error 500.
// Tiene que ser un componente cliente: el botón llama a retry(), que vuelve a pedir la página al servidor.
// Next nunca manda al navegador el mensaje de un error del servidor, así que no se filtran detalles.
export default function ErrorPagina({ retry }) {
  return (
    <main>
      <h1>Algo salió mal</h1>
      <p>No pudimos cargar esta página. Probá de nuevo en unos minutos.</p>
      <button type="button" onClick={() => retry()}>
        Reintentar
      </button>
    </main>
  );
}
