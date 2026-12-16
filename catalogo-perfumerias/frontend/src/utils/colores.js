// Color principal de cada perfumería (spec: "colores principales").
// El backend ya valida el formato #RRGGBB, pero acá se vuelve a validar porque el valor termina
// dentro de un atributo style: un dato cargado por otra vía (script, migración) no puede meter CSS.

const FORMATO_COLOR = /^#[0-9a-fA-F]{6}$/;

export const COLOR_PRINCIPAL_POR_DEFECTO = "#2b2622";
const TEXTO_CLARO = "#ffffff";
const TEXTO_OSCURO = "#1c1a17";

export function colorPrincipalValido(color) {
  return FORMATO_COLOR.test(color ?? "") ? color : COLOR_PRINCIPAL_POR_DEFECTO;
}

// Luminancia relativa según WCAG 2: cuánta luz "ve" el ojo en un color, de 0 (negro) a 1 (blanco).
function luminancia(hex) {
  const [r, g, b] = [1, 3, 5].map((inicio) => {
    const canal = parseInt(hex.slice(inicio, inicio + 2), 16) / 255;
    return canal <= 0.04045 ? canal / 12.92 : ((canal + 0.055) / 1.055) ** 2.4;
  });
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

function contraste(hexA, hexB) {
  const [clara, oscura] = [luminancia(hexA), luminancia(hexB)].sort((a, b) => b - a);
  return (clara + 0.05) / (oscura + 0.05);
}

// Texto blanco u oscuro, el que más se lea sobre el color: así cualquier color que elija
// la perfumería deja los botones legibles.
export function colorDeTextoSobre(color) {
  const fondo = colorPrincipalValido(color);
  return contraste(fondo, TEXTO_CLARO) >= contraste(fondo, TEXTO_OSCURO) ? TEXTO_CLARO : TEXTO_OSCURO;
}

// Variables CSS con los colores de la perfumería, para el style del contenedor del catálogo.
export function variablesDeColor(colorPrincipal) {
  const color = colorPrincipalValido(colorPrincipal);
  return {
    "--color-principal": color,
    "--color-principal-texto": colorDeTextoSobre(color),
  };
}
