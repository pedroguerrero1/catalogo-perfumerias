"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import estilos from "./MenuPanel.module.css";

// Secciones del panel, en el orden del menú.
const SECCIONES = [
  { href: "/admin", texto: "Inicio" },
  { href: "/admin/pedidos", texto: "Pedidos" },
  { href: "/admin/productos", texto: "Productos" },
  { href: "/admin/marcas", texto: "Marcas" },
  { href: "/admin/categorias", texto: "Categorías" },
  { href: "/admin/tipos-producto", texto: "Tipos de producto" },
  { href: "/admin/mercadopago", texto: "Mercado Pago" },
  { href: "/admin/configuracion", texto: "Configuración" },
];

// "page" si es la página actual; "true" si estamos dentro de la sección (ej.: /admin/productos/5),
// así el lector de pantalla sabe dónde está y el CSS la marca igual. Inicio solo cuenta exacto:
// si no, estaría activo en todo el panel.
function estadoActual(href, rutaActual) {
  if (rutaActual === href) {
    return "page";
  }
  if (href !== "/admin" && rutaActual.startsWith(`${href}/`)) {
    return "true";
  }
  return undefined;
}

export default function MenuPanel() {
  const rutaActual = usePathname();

  return (
    <nav aria-label="Secciones del panel">
      <ul className={`contenedor ${estilos.lista}`}>
        {SECCIONES.map(({ href, texto }) => (
          <li key={href}>
            <Link href={href} className={estilos.enlace} aria-current={estadoActual(href, rutaActual)}>
              {texto}
            </Link>
          </li>
        ))}
      </ul>
    </nav>
  );
}
