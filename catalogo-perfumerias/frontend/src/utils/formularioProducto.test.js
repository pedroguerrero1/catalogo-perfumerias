import { describe, expect, it } from "vitest";
import { aProductoRequest, valoresDelProducto } from "./formularioProducto";

const PRODUCTO = {
  id: 9,
  nombre: "Sauvage",
  marca: { id: 5, nombre: "Dior" },
  categoria: { id: 1, nombre: "Perfumes" },
  tipoProducto: { id: 2, nombre: "EDP" },
  genero: "HOMBRE",
  mililitros: 100,
  precio: 189000.5,
  stock: 0,
  activo: true,
  descripcion: null,
  notasSalida: "Bergamota",
  notasCorazon: null,
  notasFondo: null,
};

describe("formularioProducto", () => {
  it("sin producto el formulario empieza vacío", () => {
    expect(Object.values(valoresDelProducto(null)).every((valor) => valor === "")).toBe(true);
  });

  it("pasa el producto de la API a texto, con null como vacío y el stock 0 como '0'", () => {
    expect(valoresDelProducto(PRODUCTO)).toEqual({
      nombre: "Sauvage",
      marcaId: "5",
      categoriaId: "1",
      tipoProductoId: "2",
      genero: "HOMBRE",
      mililitros: "100",
      precio: "189000.5",
      stock: "0",
      descripcion: "",
      notasSalida: "Bergamota",
      notasCorazon: "",
      notasFondo: "",
    });
  });

  it("ida y vuelta devuelve el request del producto", () => {
    expect(aProductoRequest(valoresDelProducto(PRODUCTO))).toEqual({
      nombre: "Sauvage",
      marcaId: 5,
      categoriaId: 1,
      tipoProductoId: 2,
      genero: "HOMBRE",
      mililitros: 100,
      precio: 189000.5,
      stock: 0,
      descripcion: "",
      notasSalida: "Bergamota",
      notasCorazon: "",
      notasFondo: "",
    });
  });

  it("lo vacío va como null para que el backend responda qué falta", () => {
    const request = aProductoRequest(valoresDelProducto(null));

    expect(request.marcaId).toBeNull();
    expect(request.genero).toBeNull();
    expect(request.mililitros).toBeNull();
    expect(request.precio).toBeNull();
    expect(request.stock).toBeNull();
  });
});
