import { afterEach, describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import { useSesion } from "@/context/SesionContext";
import DetallePedido from "./DetallePedido";

vi.mock("@/context/SesionContext", () => ({ useSesion: vi.fn() }));

function pedido(datos) {
  return {
    id: 7,
    codigo: "K7MQ4XHT2P",
    estado: "PAGADO",
    compradorNombre: "Ana Pérez",
    compradorEmail: "ana@test.com",
    compradorTelefono: "1122334455",
    tipoEntrega: "RETIRO",
    direccionEntrega: null,
    total: 378000,
    creadoEn: "2026-12-17T17:29:25.6",
    venceEn: "2026-12-17T17:59:25.6",
    pagadoEn: "2026-12-17T17:35:00",
    items: [
      { productoId: 9, nombreProducto: "Sauvage", mililitros: 100, precioUnitario: 189000, cantidad: 2, subtotal: 378000 },
    ],
    pagos: [],
    ...datos,
  };
}

// GET devuelve los pedidos de `cargas` en orden (el último se repite); el PATCH responde con `patch(cuerpo)`.
function apiFalsa(cargas, patch) {
  let lecturas = 0;
  const llamar = vi.fn(async (ruta, { metodo = "GET", cuerpo } = {}) => {
    if (metodo === "GET") {
      return cargas[Math.min(lecturas++, cargas.length - 1)];
    }
    return patch(cuerpo);
  });
  vi.mocked(useSesion).mockReturnValue({ llamarApiConSesion: llamar });
  return llamar;
}

async function renderDetalle() {
  render(<DetallePedido id="7" />);
  await act(async () => {});
}

async function clic(nombre) {
  await act(async () => {
    fireEvent.click(screen.getByRole("button", { name: nombre }));
  });
}

describe("DetallePedido", () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("muestra el comprador, la entrega y los productos", async () => {
    const llamar = apiFalsa([pedido({ tipoEntrega: "ENVIO", direccionEntrega: "Av. Siempre Viva 742" })]);

    await renderDetalle();

    expect(llamar).toHaveBeenCalledWith("/api/admin/pedidos/7");
    expect(screen.getByRole("heading", { level: 1 }).textContent).toBe("Pedido K7MQ4XHT2P");
    expect(screen.getByRole("link", { name: "ana@test.com" }).getAttribute("href")).toBe("mailto:ana@test.com");
    expect(screen.getByRole("link", { name: "1122334455" }).getAttribute("href")).toBe("tel:1122334455");
    expect(screen.getByText("Envío a domicilio")).toBeTruthy();
    expect(screen.getByText("Av. Siempre Viva 742")).toBeTruthy();
    expect(screen.getByText("Pagado el 17/12/2026 17:35")).toBeTruthy();
    expect(screen.getByText(/Sauvage 100 ml/)).toBeTruthy();
    expect(screen.getByRole("heading", { name: "Pagos" })).toBeTruthy();
  });

  it("pagado: marca como entregado y muestra el estado nuevo sin volver a pedirlo", async () => {
    const llamar = apiFalsa([pedido()], (cuerpo) => pedido({ estado: cuerpo.estado }));
    await renderDetalle();

    await clic("Marcar como entregado");

    expect(llamar).toHaveBeenCalledWith("/api/admin/pedidos/7/estado", { metodo: "PATCH", cuerpo: { estado: "ENTREGADO" } });
    expect(screen.getByRole("status").textContent).toBe("Pedido marcado como entregado.");
    expect(screen.getByText("Entregado")).toBeTruthy();
    // Entregado no tiene más cambios desde el panel.
    expect(screen.queryByRole("button")).toBeNull();
  });

  it("pendiente de pago: cancelar pregunta antes y sin confirmar no cambia nada", async () => {
    const llamar = apiFalsa([pedido({ estado: "PENDIENTE_PAGO", pagadoEn: null })], (cuerpo) =>
      pedido({ estado: cuerpo.estado, pagadoEn: null }),
    );
    const confirmar = vi.spyOn(window, "confirm").mockReturnValue(false);
    await renderDetalle();
    expect(screen.getByText("Vence a las 17:59 si no se paga")).toBeTruthy();

    await clic("Cancelar pedido");
    expect(confirmar).toHaveBeenCalled();
    expect(llamar).toHaveBeenCalledTimes(1);

    confirmar.mockReturnValue(true);
    await clic("Cancelar pedido");
    expect(llamar).toHaveBeenCalledWith("/api/admin/pedidos/7/estado", { metodo: "PATCH", cuerpo: { estado: "CANCELADO" } });
    expect(screen.getByText("Cancelado")).toBeTruthy();
  });

  it("en revisión ofrece solo marcar como pagado", async () => {
    apiFalsa([pedido({ estado: "REQUIERE_REVISION" })]);
    await renderDetalle();
    expect(screen.getAllByRole("button").map((b) => b.textContent)).toEqual(["Marcar como pagado"]);
  });

  it("si el backend rechaza el cambio muestra su motivo y vuelve a cargar el estado real", async () => {
    vi.spyOn(window, "confirm").mockReturnValue(true);
    const llamar = apiFalsa([pedido({ estado: "PENDIENTE_PAGO", pagadoEn: null }), pedido({ estado: "VENCIDO", pagadoEn: null })], () => {
      throw new ErrorApi({ status: 409, mensaje: "Un pedido vencido no se puede pasar a cancelado" });
    });
    await renderDetalle();

    await clic("Cancelar pedido");

    expect(screen.getByRole("alert").textContent).toBe("Un pedido vencido no se puede pasar a cancelado");
    expect(llamar.mock.calls.filter(([, opciones]) => !opciones)).toHaveLength(2);
    expect(screen.getByText("Vencido")).toBeTruthy();
    expect(screen.queryByRole("button")).toBeNull();
  });

  it("un pedido que no existe o es de otra perfumería se explica sin mostrar datos", async () => {
    vi.mocked(useSesion).mockReturnValue({
      llamarApiConSesion: vi.fn(async () => {
        throw new ErrorApi({ status: 404, mensaje: "Pedido con id 7 no encontrado" });
      }),
    });

    await renderDetalle();

    expect(screen.getByText(/No encontramos este pedido/)).toBeTruthy();
    expect(screen.getByRole("link", { name: "Volver al listado" }).getAttribute("href")).toBe("/admin/pedidos");
  });
});
