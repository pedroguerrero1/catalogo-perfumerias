import { describe, expect, it } from "vitest";
import { leerNumeroDePagina, urlDePagina } from "./paginacion";

describe("leerNumeroDePagina", () => {
  it("sin el parámetro es la primera página", () => {
    expect(leerNumeroDePagina(undefined)).toBe(1);
  });

  it("lee un entero positivo", () => {
    expect(leerNumeroDePagina("1")).toBe(1);
    expect(leerNumeroDePagina("12")).toBe(12);
  });

  it.each(["", "0", "-1", "1.5", "abc", "02", "9999999"])("rechaza %j", (valor) => {
    expect(leerNumeroDePagina(valor)).toBeNull();
  });

  it("rechaza el parámetro repetido (?pagina=1&pagina=2 llega como lista)", () => {
    expect(leerNumeroDePagina(["1", "2"])).toBeNull();
  });
});

describe("urlDePagina", () => {
  it("la primera página va sin ?pagina=", () => {
    expect(urlDePagina("/lumiere", {}, 1)).toBe("/lumiere");
  });

  it("las demás llevan el número", () => {
    expect(urlDePagina("/lumiere", { pagina: "3" }, 2)).toBe("/lumiere?pagina=2");
  });

  it("conserva los demás parámetros y descarta los vacíos o repetidos", () => {
    expect(urlDePagina("/lumiere", { buscar: "dior", orden: "", marca: ["1", "2"] }, 2)).toBe(
      "/lumiere?buscar=dior&pagina=2",
    );
  });
});
