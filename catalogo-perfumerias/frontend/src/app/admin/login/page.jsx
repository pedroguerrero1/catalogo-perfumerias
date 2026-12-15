import FormularioLogin from "@/components/admin/FormularioLogin";

export const metadata = {
  title: "Iniciar sesión",
};

export default function PaginaLogin() {
  return (
    <main>
      <h1>Iniciar sesión</h1>
      <FormularioLogin />
    </main>
  );
}
