import { afterEach, beforeEach, describe, expect, it } from "vitest";
import { act, renderHook } from "@testing-library/react";
import { useCarrito } from "./useCarrito";

const sauvage = {
  id: 9,
  slug: "dior-sauvage-edp-100ml",
  nombre: "Sauvage",
  marca: { id: 10, nombre: "Dior" },
  mililitros: 100,
  precio: 189000,
  disponible: true,
};

describe("useCarrito", () => {
  beforeEach(() => localStorage.clear());
  afterEach(() => localStorage.clear());

  it("empieza vacío y guarda lo que se agrega en localStorage", () => {
    const { result } = renderHook(() => useCarrito("lumiere"));
    expect(result.current.items).toEqual([]);

    act(() => result.current.agregar(sauvage));

    expect(result.current.unidades).toBe(1);
    expect(result.current.total).toBe(189000);
    expect(JSON.parse(localStorage.getItem("catalogo-perfumerias.carrito.lumiere"))[0].productoId).toBe(9);
  });

  it("todos los componentes que usan el carrito ven el cambio (encabezado y tarjeta)", () => {
    const encabezado = renderHook(() => useCarrito("lumiere"));
    const tarjeta = renderHook(() => useCarrito("lumiere"));

    act(() => tarjeta.result.current.agregar(sauvage, 2));

    expect(encabezado.result.current.unidades).toBe(2);
  });

  it("cada perfumería tiene su propio carrito", () => {
    const lumiere = renderHook(() => useCarrito("lumiere"));
    const ambar = renderHook(() => useCarrito("ambar"));

    act(() => lumiere.result.current.agregar(sauvage));

    expect(ambar.result.current.items).toEqual([]);
  });

  it("cambia cantidades, quita y al quedar vacío borra la clave", () => {
    const { result } = renderHook(() => useCarrito("lumiere"));
    act(() => result.current.agregar(sauvage));

    act(() => result.current.cambiarCantidad(9, 4));
    expect(result.current.unidades).toBe(4);

    act(() => result.current.quitar(9));
    expect(result.current.items).toEqual([]);
    expect(localStorage.getItem("catalogo-perfumerias.carrito.lumiere")).toBeNull();
  });

  it("vaciar deja el carrito sin productos", () => {
    const { result } = renderHook(() => useCarrito("lumiere"));
    act(() => result.current.agregar(sauvage));

    act(() => result.current.vaciar());

    expect(result.current.unidades).toBe(0);
  });
});
