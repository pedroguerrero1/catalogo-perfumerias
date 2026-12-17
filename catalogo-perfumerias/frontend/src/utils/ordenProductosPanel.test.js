import { describe, expect, it } from "vitest";
import { leerOrdenProductos } from "./ordenProductosPanel";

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
