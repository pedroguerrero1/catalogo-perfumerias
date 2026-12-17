import { describe, expect, it } from "vitest";
import { leerBusquedaProductos, leerOrdenProductos } from "./parametrosProductosPanel";

describe("leerBusquedaProductos", () => {
  it("devuelve el texto sin espacios de los costados", () => {
    expect(leerBusquedaProductos("  sauv ")).toBe("sauv");
  });

  it("ausente, repetido en la URL o solo espacios: sin búsqueda", () => {
    expect(leerBusquedaProductos(undefined)).toBe("");
    expect(leerBusquedaProductos(["a", "b"])).toBe("");
    expect(leerBusquedaProductos("   ")).toBe("");
  });

  it("recorta a 100 caracteres, el tope del backend", () => {
    expect(leerBusquedaProductos("a".repeat(150))).toHaveLength(100);
  });
});

describe("leerOrdenProductos", () => {
  it("acepta los órdenes del backend", () => {
    expect(leerOrdenProductos("STOCK_ASC")).toBe("STOCK_ASC");
    expect(leerOrdenProductos("PRECIO_DESC")).toBe("PRECIO_DESC");
  });

  it("sin valor, con uno desconocido o repetido en la URL usa el orden por nombre", () => {
    expect(leerOrdenProductos(undefined)).toBe("NOMBRE");
    expect(leerOrdenProductos("stock_asc")).toBe("NOMBRE");
    expect(leerOrdenProductos(["STOCK_ASC", "NOMBRE"])).toBe("NOMBRE");
  });
});
