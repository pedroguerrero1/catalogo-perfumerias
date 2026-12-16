import estilos from "./PaginaMensaje.module.css";

// Página con un mensaje centrado y una acción: 404, error, inicio de la plataforma.
export default function PaginaMensaje({ titulo, children, accion }) {
  return (
    <main className={`contenedor ${estilos.pagina}`}>
      <h1>{titulo}</h1>
      {children && <p className={estilos.texto}>{children}</p>}
      {accion}
    </main>
  );
}
