import { Cormorant_Garamond, Manrope } from "next/font/google";
import "@/styles/globals.css";

// next/font descarga las fuentes al hacer el build y las sirve desde el propio sitio:
// el navegador no llama a Google y el texto no "salta" al cargar la fuente.
const cormorant = Cormorant_Garamond({
  subsets: ["latin"],
  weight: ["500", "600"],
  variable: "--fuente-cormorant",
});

const manrope = Manrope({
  subsets: ["latin"],
  variable: "--fuente-manrope",
});

// Layout raíz: envuelve todas las páginas (catálogo público y panel).
// El título y la descripción de cada perfumería los pone su propio layout (D-029).
export const metadata = {
  title: "Catálogo de Perfumerías",
  description: "Catálogos digitales para perfumerías.",
};

export default function RootLayout({ children }) {
  return (
    <html lang="es" className={`${cormorant.variable} ${manrope.variable}`}>
      <body>{children}</body>
    </html>
  );
}
