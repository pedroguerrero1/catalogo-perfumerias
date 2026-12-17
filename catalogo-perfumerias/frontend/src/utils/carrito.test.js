import { describe, expect, it } from "vitest";
import {
  agregarProducto,
  calcularTotal,
  cambiarCantidad,
  CANTIDAD_MAXIMA,
  contarUnidades,
  leerCarrito,
  quitarProducto,
} from "./carrito";

const sauvage = {
  id: 9,
  slug: "dior-sauvage-edp-100ml",
  nombre: "Sauvage",
  marca: { id: 10, nombre: "Dior" },
  mililitros: 100,
  precio: 189000,
  imagenUrl: null,
  disponible: true,
};
const idole = { ...sauvage, id: 12, slug: "lancome-idole", nombre: "Idôle", marca: { id: 11, nombre: "Lancôme" }, precio: 0.1 };

describe("carrito", () => {
  it("agregar un producto nuevo guarda lo que se muestra y la cantidad", () => {
    expect(agregarProducto([], sauvage)).toEqual([
      {
        productoId: 9,
        slug: "dior-sauvage-edp-100ml",
        nombre: "Sauvage",
        marca: "Dior",
        mililitros: 100,
        precio: 189000,
        imagenUrl: null,
        cantidad: 1,
      },
    ]);
  });

  it("agregar un producto que ya está suma la cantidad en vez de repetirlo", () => {
    const items = agregarProducto(agregarProducto([], sauvage), sauvage, 2);

    expect(items).toHaveLength(1);
    expect(items[0].cantidad).toBe(3);
  });

  it("agregar de nuevo actualiza el precio guardado con el del catálogo", () => {
    const items = agregarProducto(agregarProducto([], sauvage), { ...sauvage, precio: 199000 });

    expect(items[0].precio).toBe(199000);
  });

  it("la cantidad queda entre 1 y el máximo que acepta el backend", () => {
    const items = agregarProducto([], sauvage);

    expect(cambiarCantidad(items, 9, 0)[0].cantidad).toBe(1);
    expect(cambiarCantidad(items, 9, 500)[0].cantidad).toBe(CANTIDAD_MAXIMA);
    expect(agregarProducto(cambiarCantidad(items, 9, 98), sauvage, 5)[0].cantidad).toBe(CANTIDAD_MAXIMA);
  });

  it("quitar saca solo ese producto", () => {
    const items = agregarProducto(agregarProducto([], sauvage), idole);

    expect(quitarProducto(items, 9).map((item) => item.productoId)).toEqual([12]);
  });

  it("cuenta unidades y suma el total en centavos, sin errores de decimales", () => {
    // 0.1 × 3 en decimales da 0.30000000000000004.
    const items = cambiarCantidad(agregarProducto(agregarProducto([], sauvage, 2), idole), 12, 3);

    expect(contarUnidades(items)).toBe(5);
    expect(calcularTotal(items)).toBe(378000.3);
    expect(calcularTotal([])).toBe(0);
  });

  it("un carrito guardado roto o con items inválidos no rompe: se lee lo que sirve", () => {
    const valido = agregarProducto([], sauvage)[0];

    expect(leerCarrito(null)).toEqual([]);
    expect(leerCarrito("{no es json")).toEqual([]);
    expect(leerCarrito('{"productoId": 9}')).toEqual([]);
    expect(leerCarrito(JSON.stringify([valido, { productoId: "9" }, { ...valido, cantidad: 0 }, null]))).toEqual([
      valido,
    ]);
  });
});
