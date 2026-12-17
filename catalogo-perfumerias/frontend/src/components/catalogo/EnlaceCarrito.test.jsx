import { afterEach, beforeEach, describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import { agregarProducto, cambiarCantidad } from "@/utils/carrito";
import EnlaceCarrito from "./EnlaceCarrito";

const sauvage = { id: 9, slug: "sauvage", nombre: "Sauvage", marca: { nombre: "Dior" }, mililitros: 100, precio: 189000 };

describe("EnlaceCarrito", () => {
  beforeEach(() => localStorage.clear());
  afterEach(() => localStorage.clear());

  it("sin productos es solo el enlace al carrito de la perfumería", () => {
    render(<EnlaceCarrito slugPerfumeria="lumiere" />);

    const enlace = screen.getByRole("link", { name: "Carrito" });
    expect(enlace.getAttribute("href")).toBe("/lumiere/carrito");
    expect(enlace.textContent).toBe("Carrito");
  });

  it("muestra las unidades y las anuncia en el nombre del enlace", () => {
    const items = cambiarCantidad(agregarProducto([], sauvage), 9, 3);
    localStorage.setItem("catalogo-perfumerias.carrito.lumiere", JSON.stringify(items));

    render(<EnlaceCarrito slugPerfumeria="lumiere" />);

    expect(screen.getByRole("link", { name: "Carrito, 3 productos" }).textContent).toBe("Carrito3");
  });
});
