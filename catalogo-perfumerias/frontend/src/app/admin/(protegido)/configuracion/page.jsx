import ConfiguracionPerfumeria from "@/components/admin/ConfiguracionPerfumeria";

// Componente de servidor solo para poner el título; la pantalla es cliente (D-001).
export const metadata = { title: "Configuración" };

export default function ConfiguracionPage() {
  return <ConfiguracionPerfumeria />;
}
