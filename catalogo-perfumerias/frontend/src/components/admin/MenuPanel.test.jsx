import { describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import { usePathname } from "next/navigation";
import MenuPanel from "./MenuPanel";

vi.mock("next/navigation", () => ({ usePathname: vi.fn() }));

function renderEn(ruta) {
  vi.mocked(usePathname).mockReturnValue(ruta);
  render(<MenuPanel />);
}

function enlace(texto) {
  return screen.getByRole("link", { name: texto });
}

describe("MenuPanel", () => {
  it("muestra todas las secciones del panel", () => {
    renderEn("/admin");

    const destinos = screen.getAllByRole("link").map((e) => e.getAttribute("href"));
    expect(destinos).toEqual([
      "/admin",
      "/admin/pedidos",
      "/admin/productos",
      "/admin/marcas",
      "/admin/categorias",
      "/admin/tipos-producto",
      "/admin/mercadopago",
      "/admin/configuracion",
    ]);
  });

  it("marca la página actual", () => {
    renderEn("/admin/marcas");

    expect(enlace("Marcas").getAttribute("aria-current")).toBe("page");
    expect(enlace("Inicio").getAttribute("aria-current")).toBeNull();
  });

  it("marca la sección en una página interna, sin marcar Inicio", () => {
    renderEn("/admin/productos/5");

    expect(enlace("Productos").getAttribute("aria-current")).toBe("true");
    expect(enlace("Inicio").getAttribute("aria-current")).toBeNull();
  });

  it("no confunde secciones que empiezan igual", () => {
    renderEn("/admin/productos-viejos");

    expect(enlace("Productos").getAttribute("aria-current")).toBeNull();
  });
});
