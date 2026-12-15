// Panel de administración. El login y la protección llegan en la 8.5; los listados, en la Etapa 10.
// Al ser una ruta fija, /admin gana sobre /[slug]: ninguna perfumería puede ocupar esta URL (D-004).
export const metadata = {
  title: "Panel de administración",
  // El panel no tiene nada que buscar en Google.
  robots: { index: false, follow: false },
};

export default function PanelInicio() {
  return (
    <main>
      <h1>Panel de administración</h1>
    </main>
  );
}
