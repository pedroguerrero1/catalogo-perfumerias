"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { useSesion } from "@/context/SesionContext";
import MenuPanel from "@/components/admin/MenuPanel";
import estilos from "./layout.module.css";

// Páginas del panel que necesitan sesión. El grupo (protegido) no aparece en la URL:
// /admin usa este layout y /admin/login no.
// Sin token manda al login. Es comodidad, no seguridad: sin token válido la API responde 401 igual.
export default function PanelProtegidoLayout({ children }) {
  const { token, cargando, cerrarSesion } = useSesion();
  const router = useRouter();

  useEffect(() => {
    if (!cargando && !token) {
      router.replace("/admin/login");
    }
  }, [cargando, token, router]);

  // Mientras se lee localStorage, o justo antes de ir al login, no se muestra nada del panel.
  if (!token) {
    return null;
  }

  return (
    <>
      <header className={estilos.encabezado}>
        <div className={`contenedor ${estilos.barra}`}>
          <span className={estilos.marca}>Panel</span>
          <button type="button" onClick={cerrarSesion} className="boton boton-secundario">
            Cerrar sesión
          </button>
        </div>
        <MenuPanel />
      </header>
      {children}
    </>
  );
}
