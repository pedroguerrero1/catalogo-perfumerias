import FormularioLogin from "@/components/admin/FormularioLogin";
import estilos from "./page.module.css";

export const metadata = {
  title: "Iniciar sesión",
};

export default function PaginaLogin() {
  return (
    <main className={estilos.pagina}>
      <div className={estilos.tarjeta}>
        <h1 className={estilos.titulo}>Iniciar sesión</h1>
        <p className={estilos.subtitulo}>Panel de administración de tu perfumería</p>
        <FormularioLogin />
      </div>
    </main>
  );
}
