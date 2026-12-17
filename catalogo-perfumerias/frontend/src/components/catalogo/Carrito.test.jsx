import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import { crearPedido } from "@/services/pedidoPublicoService";
import { agregarProducto } from "@/utils/carrito";
import Carrito from "./Carrito";

const router = { push: vi.fn() };
vi.mock("next/navigation", () => ({ useRouter: () => router }));
vi.mock("@/services/pedidoPublicoService", () => ({ crearPedido: vi.fn() }));

const CLAVE = "catalogo-perfumerias.carrito.lumiere";

const sauvage = {
  id: 9,
  slug: "dior-sauvage-edp-100ml",
  nombre: "Sauvage",
  marca: { id: 10, nombre: "Dior" },
  mililitros: 100,
  precio: 189000,
};
const idole = { ...sauvage, id: 12, slug: "lancome-idole-50ml", nombre: "Idôle", marca: { id: 11, nombre: "Lancôme" }, mililitros: 50, precio: 150000 };

function conCarrito(...productos) {
  const items = productos.reduce((lista, producto) => agregarProducto(lista, producto), []);
  localStorage.setItem(CLAVE, JSON.stringify(items));
}

describe("Carrito", () => {
  beforeEach(() => {
    localStorage.clear();
    router.push.mockReset();
    vi.mocked(crearPedido).mockReset();
  });
  afterEach(() => localStorage.clear());

  it("vacío invita a ver los productos de la perfumería", () => {
    render(<Carrito slugPerfumeria="lumiere" />);

    expect(screen.getByText("Tu carrito está vacío.")).toBeTruthy();
    expect(screen.getByRole("link", { name: "Ver productos" }).getAttribute("href")).toBe("/lumiere");
  });

  it("muestra cada producto con su enlace y el total estimado", () => {
    conCarrito(sauvage, idole);

    render(<Carrito slugPerfumeria="lumiere" />);

    expect(screen.getByRole("link", { name: "Sauvage 100 ml" }).getAttribute("href")).toBe(
      "/lumiere/productos/dior-sauvage-edp-100ml",
    );
    expect(screen.getByRole("link", { name: "Idôle 50 ml" })).toBeTruthy();
    expect(screen.getByText("Total").nextSibling.textContent).toMatch(/339\.000/);
  });

  it("sumar y restar unidades cambia el subtotal y el total", () => {
    conCarrito(sauvage);
    render(<Carrito slugPerfumeria="lumiere" />);
    const grupo = screen.getByRole("group", { name: "Cantidad de Sauvage" });

    fireEvent.click(screen.getByRole("button", { name: "Sumar una unidad" }));

    expect(grupo.textContent).toContain("2");
    expect(screen.getByText("Total").nextSibling.textContent).toMatch(/378\.000/);

    fireEvent.click(screen.getByRole("button", { name: "Quitar una unidad" }));
    expect(grupo.textContent).toContain("1");
    // Con 1 no se puede bajar más: para sacarlo está "Quitar".
    expect(screen.getByRole("button", { name: "Quitar una unidad" }).disabled).toBe(true);
  });

  it("quitar el último producto deja el carrito vacío", () => {
    conCarrito(sauvage);
    render(<Carrito slugPerfumeria="lumiere" />);

    fireEvent.click(screen.getByRole("button", { name: "Quitar" }));

    expect(screen.getByText("Tu carrito está vacío.")).toBeTruthy();
  });

  it("al confirmar el pedido vacía el carrito y abre la página del pedido", async () => {
    conCarrito(sauvage);
    vi.mocked(crearPedido).mockResolvedValue({ codigo: "K7MQ4XHT2P", estado: "PENDIENTE_PAGO" });
    render(<Carrito slugPerfumeria="lumiere" />);

    fireEvent.click(screen.getByRole("button", { name: "Confirmar pedido" }));

    expect((await screen.findByRole("status")).textContent).toContain("K7MQ4XHT2P");
    expect(crearPedido.mock.calls[0][2]).toEqual([expect.objectContaining({ productoId: 9, cantidad: 1 })]);
    expect(localStorage.getItem(CLAVE)).toBeNull();
    expect(router.push).toHaveBeenCalledWith("/lumiere/pedido/K7MQ4XHT2P");
  });
});
