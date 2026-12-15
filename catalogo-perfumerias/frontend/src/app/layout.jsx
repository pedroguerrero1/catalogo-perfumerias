// Layout raíz: envuelve todas las páginas (catálogo público y panel).
// El título y la descripción de cada perfumería los pone su propio layout (Etapa 8.4).
export const metadata = {
  title: "Catálogo de Perfumerías",
  description: "Catálogos digitales para perfumerías.",
};

export default function RootLayout({ children }) {
  return (
    <html lang="es">
      <body>{children}</body>
    </html>
  );
}
