import { describe, expect, it, vi } from "vitest";
import { cambiarEstadoPedido, rutaListadoPedidos, rutaPedido } from "./pedidosPanelService";

describe("rutaListadoPedidos", () => {
  it("convierte la página de la URL (desde 1) a la de la API (desde 0) y sin estado no lo manda", () => {
    expect(rutaListadoPedidos(1)).toBe("/api/admin/pedidos?pagina=0&tamanio=20");
  });

  it("con estado filtra por ese estado", () => {
    expect(rutaListadoPedidos(3, "PAGADO")).toBe("/api/admin/pedidos?pagina=2&tamanio=20&estado=PAGADO");
  });
});

describe("rutaPedido", () => {
  it("arma la ruta del detalle", () => {
    expect(rutaPedido("7")).toBe("/api/admin/pedidos/7");
  });
});

describe("cambiarEstadoPedido", () => {
  it("manda solo el estado nuevo con PATCH", async () => {
    const llamar = vi.fn(async () => ({ id: 7, estado: "ENTREGADO" }));

    expect(await cambiarEstadoPedido(llamar, 7, "ENTREGADO")).toEqual({ id: 7, estado: "ENTREGADO" });
    expect(llamar).toHaveBeenCalledWith("/api/admin/pedidos/7/estado", {
      metodo: "PATCH",
      cuerpo: { estado: "ENTREGADO" },
    });
  });
});
