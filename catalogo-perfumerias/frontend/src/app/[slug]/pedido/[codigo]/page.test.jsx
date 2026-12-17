import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import { obtenerPedidoPublico } from "@/services/pedidoPublicoService";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import PaginaPedido, { generateMetadata } from "./page";

vi.mock("@/services/perfumeriaPublicaService", () => ({ obtenerPerfumeriaPublica: vi.fn() }));
vi.mock("@/services/pedidoPublicoService", () => ({ obtenerPedidoPublico: vi.fn() }));
vi.mock("next/navigation", () => ({
  notFound: vi.fn(() => {
    throw new Error("NEXT_NOT_FOUND");
  }),
}));

const LUMIERE = { slug: "lumiere", nombre: "Perfumería Lumière", whatsapp: "5491122334455" };
const PEDIDO = {
  codigo: "K7MQ4XHT2P",
  estado: "PENDIENTE_PAGO",
  tipoEntrega: "ENVIO",
  total: 378000,
  creadoEn: "2026-12-17T16:45:37",
  venceEn: "2026-12-17T17:15:37",
  pagadoEn: null,
  items: [{ productoId: 9, nombreProducto: "Sauvage", mililitros: 100, precioUnitario: 189000, cantidad: 2, subtotal: 378000 }],
};

const props = (codigo = "K7MQ4XHT2P") => ({ params: Promise.resolve({ slug: "lumiere", codigo }) });

describe("página del pedido", () => {
  beforeEach(() => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(LUMIERE);
    vi.mocked(obtenerPedidoPublico).mockResolvedValue(PEDIDO);
  });

  it("no se indexa", async () => {
    expect(await generateMetadata(props("k7mq4xht2p"))).toEqual({
      title: "Pedido K7MQ4XHT2P",
      robots: { index: false, follow: false },
    });
  });

  it("pendiente de pago muestra el estado, hasta cuándo se reserva, los items y el total", async () => {
    render(await PaginaPedido(props()));

    expect(obtenerPedidoPublico).toHaveBeenCalledWith("lumiere", "K7MQ4XHT2P");
    expect(screen.getByRole("heading", { level: 1 }).textContent).toBe("K7MQ4XHT2P");
    expect(screen.getByText("Pendiente de pago")).toBeTruthy();
    expect(screen.getByText(/se reserva hasta las 17:15/)).toBeTruthy();
    expect(screen.getByText(/Sauvage 100 ml/)).toBeTruthy();
    expect(screen.getByText("Total").nextSibling.textContent).toMatch(/378\.000/);
    expect(screen.getByText(/Envío a domicilio/)).toBeTruthy();
    // Sin pago confirmado no se ofrece coordinar la entrega.
    expect(screen.queryByRole("link", { name: "Coordinar entrega por WhatsApp" })).toBeNull();
  });

  it("pagado ofrece coordinar la entrega por WhatsApp con el número de la perfumería", async () => {
    vi.mocked(obtenerPedidoPublico).mockResolvedValue({ ...PEDIDO, estado: "PAGADO" });

    render(await PaginaPedido(props()));

    expect(screen.getByText("Pagado")).toBeTruthy();
    const whatsapp = screen.getByRole("link", { name: "Coordinar entrega por WhatsApp" });
    expect(whatsapp.getAttribute("href")).toMatch(/^https:\/\/wa\.me\/5491122334455\?text=.*K7MQ4XHT2P/);
    expect(screen.queryByText(/se reserva hasta/)).toBeNull();
  });

  it("un código inexistente o de otra perfumería da 404", async () => {
    vi.mocked(obtenerPedidoPublico).mockResolvedValue(null);

    await expect(PaginaPedido(props("NOEXISTE00"))).rejects.toThrow("NEXT_NOT_FOUND");
  });
});
