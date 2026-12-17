import { afterEach, beforeEach, describe, expect, it } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import BotonesCompra from "./BotonesCompra";

const CLAVE = "catalogo-perfumerias.carrito.lumiere";

const producto = (cambios = {}) => ({
  id: 9,
  slug: "dior-sauvage-edp-100ml",
  nombre: "Sauvage",
  marca: { id: 10, nombre: "Dior" },
  mililitros: 100,
  precio: 189000,
  disponible: true,
  ...cambios,
});

function guardado() {
  return JSON.parse(localStorage.getItem(CLAVE) ?? "[]");
}

describe("BotonesCompra", () => {
  beforeEach(() => {
    localStorage.clear();
  });
  afterEach(() => localStorage.clear());

  it("Comprar es un enlace al carrito que agrega el producto al tocarlo", () => {
    render(<BotonesCompra producto={producto()} slugPerfumeria="lumiere" pagosHabilitados />);
    const comprar = screen.getByRole("link", { name: "Comprar" });

    fireEvent.click(comprar);

    expect(comprar.getAttribute("href")).toBe("/lumiere/carrito");
    expect(guardado()).toHaveLength(1);
  });

  it("Agregar al carrito lo agrega, avisa y deja seguir mirando", () => {
    render(<BotonesCompra producto={producto()} slugPerfumeria="lumiere" pagosHabilitados />);

    fireEvent.click(screen.getByRole("button", { name: "Agregar al carrito" }));

    expect(guardado()[0].cantidad).toBe(1);
    expect(screen.getByRole("status").textContent).toContain("Agregado");
    expect(screen.getByRole("link", { name: "Ver carrito" }).getAttribute("href")).toBe("/lumiere/carrito");
  });

  it("en la tarjeta solo muestra Agregar al carrito", () => {
    render(<BotonesCompra producto={producto()} slugPerfumeria="lumiere" pagosHabilitados soloAgregar />);

    expect(screen.queryByRole("link", { name: "Comprar" })).toBeNull();
    expect(screen.getByRole("button", { name: "Agregar al carrito" })).toBeTruthy();
  });

  it("sin pagos habilitados en la perfumería no muestra botones: el catálogo es una vitrina (D-036)", () => {
    const { container } = render(
      <BotonesCompra producto={producto()} slugPerfumeria="lumiere" pagosHabilitados={false} />,
    );

    expect(container.innerHTML).toBe("");
  });

  it("si la página no dice si hay pagos habilitados, no vende", () => {
    const { container } = render(<BotonesCompra producto={producto()} slugPerfumeria="lumiere" />);

    expect(container.innerHTML).toBe("");
  });

  it("un producto sin stock no muestra botones de compra", () => {
    const { container } = render(<BotonesCompra producto={producto({ disponible: false })} slugPerfumeria="lumiere" pagosHabilitados />);

    expect(container.innerHTML).toBe("");
  });
});
