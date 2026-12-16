import { describe, expect, it } from "vitest";
import { COLOR_PRINCIPAL_POR_DEFECTO, colorDeTextoSobre, colorPrincipalValido, variablesDeColor } from "./colores";

describe("colorPrincipalValido", () => {
  it.each(["#7A3E9D", "#7a3e9d", "#000000"])("acepta %s", (color) => {
    expect(colorPrincipalValido(color)).toBe(color);
  });

  it.each([null, undefined, "", "red", "#fff", "7A3E9D", "#7A3E9G", "#7A3E9D;background:url(x)", "#7A3E9D "])(
    "con %j usa el color por defecto",
    (color) => {
      expect(colorPrincipalValido(color)).toBe(COLOR_PRINCIPAL_POR_DEFECTO);
    },
  );
});

describe("colorDeTextoSobre", () => {
  it.each([
    ["#7A3E9D", "#ffffff"], // violeta de Lumière
    ["#000000", "#ffffff"],
    ["#1F4E3D", "#ffffff"], // verde oscuro
    ["#FFFFFF", "#1c1a17"],
    ["#F5D76E", "#1c1a17"], // amarillo: el blanco no se leería
    ["#C9A227", "#1c1a17"], // dorado
  ])("sobre %s usa %s", (fondo, texto) => {
    expect(colorDeTextoSobre(fondo)).toBe(texto);
  });

  it("con un color inválido calcula sobre el color por defecto", () => {
    expect(colorDeTextoSobre("no-es-color")).toBe(colorDeTextoSobre(COLOR_PRINCIPAL_POR_DEFECTO));
  });
});

describe("variablesDeColor", () => {
  it("arma las variables CSS del color y su texto", () => {
    expect(variablesDeColor("#7A3E9D")).toEqual({
      "--color-principal": "#7A3E9D",
      "--color-principal-texto": "#ffffff",
    });
  });

  it("sin color de la perfumería usa el de la plataforma", () => {
    expect(variablesDeColor(null)["--color-principal"]).toBe(COLOR_PRINCIPAL_POR_DEFECTO);
  });
});
