import { beforeEach, describe, expect, it, vi } from "vitest";
import { llamarApi, llamarApiSiExiste } from "./api";
import { crearPedido, iniciarPago, obtenerPedidoPublico } from "./pedidoPublicoService";

vi.mock("./api", () => ({ llamarApi: vi.fn(), llamarApiSiExiste: vi.fn() }));

const COMPRADOR = {
  compradorNombre: "Ana Pérez",
  compradorEmail: "ana@test.com",
  compradorTelefono: "1122334455",
  tipoEntrega: "RETIRO",
  direccionEntrega: "",
};

describe("crearPedido", () => {
  beforeEach(() => {
    vi.mocked(llamarApi).mockReset();
  });

  it("manda los datos del comprador y de cada item solo producto y cantidad, nunca el precio", async () => {
    const items = [{ productoId: 9, cantidad: 2, nombre: "Sauvage", precio: 189000, imagenUrl: null }];

    await crearPedido("lumiere", COMPRADOR, items);

    expect(llamarApi).toHaveBeenCalledWith("/api/publico/lumiere/pedidos", {
      metodo: "POST",
      cuerpo: { ...COMPRADOR, items: [{ productoId: 9, cantidad: 2 }] },
    });
  });
});

describe("iniciarPago", () => {
  it("pide la URL de Checkout Pro con POST, sin body: el backend arma todo desde el pedido guardado", async () => {
    vi.mocked(llamarApi).mockReset();
    vi.mocked(llamarApi).mockResolvedValue({ urlPago: "https://mp.test/p1" });

    expect(await iniciarPago("lumiere", "K7MQ4XHT2P")).toEqual({ urlPago: "https://mp.test/p1" });
    expect(llamarApi).toHaveBeenCalledWith("/api/publico/lumiere/pedidos/K7MQ4XHT2P/pago", { metodo: "POST" });
  });
});

describe("obtenerPedidoPublico", () => {
  beforeEach(() => {
    vi.mocked(llamarApiSiExiste).mockReset();
  });

  it("pide el pedido por código dentro de la perfumería", async () => {
    vi.mocked(llamarApiSiExiste).mockResolvedValue({ codigo: "K7MQ4XHT2P" });

    expect(await obtenerPedidoPublico("lumiere", "K7MQ4XHT2P")).toEqual({ codigo: "K7MQ4XHT2P" });
    expect(llamarApiSiExiste).toHaveBeenCalledWith("/api/publico/lumiere/pedidos/K7MQ4XHT2P");
  });

  it("un código con otra forma no llega a la API", async () => {
    expect(await obtenerPedidoPublico("lumiere", "../admin")).toBeNull();
    expect(await obtenerPedidoPublico("lumiere", "CORTO")).toBeNull();
    expect(llamarApiSiExiste).not.toHaveBeenCalled();
  });
});
