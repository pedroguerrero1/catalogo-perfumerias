import { describe, expect, it } from "vitest";
import { hayQueLimpiar, leerFiltros, tieneFiltros } from "./filtrosCatalogo";

describe("leerFiltros", () => {
  it("sin parámetros no hay filtros", () => {
    expect(leerFiltros({})).toEqual({});
  });

  it("conserva los valores válidos", () => {
    const parametros = {
      buscar: "  sauvage ",
      marca: "3",
      categoria: "12",
      genero: "MUJER",
      precioMin: "1000",
      precioMax: "50000.5",
      orden: "PRECIO_DESC",
    };

    expect(leerFiltros(parametros)).toEqual({
      buscar: "sauvage",
      marca: "3",
      categoria: "12",
      genero: "MUJER",
      precioMin: "1000",
      precioMax: "50000.5",
      orden: "PRECIO_DESC",
    });
  });

  it("descarta los vacíos que manda el formulario", () => {
    expect(leerFiltros({ buscar: "", marca: "", genero: "", precioMin: "", orden: "" })).toEqual({});
  });

  it.each([
    ["marca", "abc"],
    ["marca", "0"],
    ["categoria", "-4"],
    ["genero", "OTRO"],
    ["genero", "mujer"],
    ["precioMin", "-1"],
    ["precioMax", "1e9"],
    ["orden", "STOCK_ASC"],
    ["marca", ["1", "2"]],
  ])("ignora %s=%j", (nombre, valor) => {
    expect(leerFiltros({ [nombre]: valor })).toEqual({});
  });

  it("el orden por defecto no cuenta como filtro", () => {
    expect(leerFiltros({ orden: "NOMBRE" })).toEqual({});
  });

  it("recorta una búsqueda de más de 100 caracteres", () => {
    expect(leerFiltros({ buscar: "a".repeat(150) }).buscar).toHaveLength(100);
  });
});

describe("tieneFiltros", () => {
  it("es true con cualquier filtro u orden", () => {
    expect(tieneFiltros({})).toBe(false);
    expect(tieneFiltros({ orden: "PRECIO_ASC" })).toBe(true);
  });
});

describe("hayQueLimpiar", () => {
  it("no, si todo lo que llegó era válido", () => {
    const parametros = { buscar: "dior", pagina: "2" };
    expect(hayQueLimpiar(parametros, leerFiltros(parametros))).toBe(false);
  });

  it("sí, con los campos vacíos del formulario", () => {
    const parametros = { buscar: "dior", marca: "", genero: "" };
    expect(hayQueLimpiar(parametros, leerFiltros(parametros))).toBe(true);
  });

  it("sí, con un valor inválido o el orden por defecto escrito", () => {
    expect(hayQueLimpiar({ marca: "abc" }, {})).toBe(true);
    expect(hayQueLimpiar({ orden: "NOMBRE" }, {})).toBe(true);
  });

  it("no, por parámetros que no son filtros (campañas, redes)", () => {
    expect(hayQueLimpiar({ utm_source: "instagram", fbclid: "x" }, {})).toBe(false);
  });
});
