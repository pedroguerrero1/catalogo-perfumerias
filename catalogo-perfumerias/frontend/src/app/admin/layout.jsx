import { SesionProvider } from "@/context/SesionContext";

// Todo lo que está bajo /admin: login y panel. Al ser una ruta fija, gana sobre /[slug] (D-004).
export const metadata = {
  title: {
    default: "Panel de administración",
    template: "%s | Panel de administración",
  },
  // El panel no tiene nada que buscar en Google.
  robots: { index: false, follow: false },
};

export default function AdminLayout({ children }) {
  return <SesionProvider>{children}</SesionProvider>;
}
