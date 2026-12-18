import { beforeEach, describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import { iniciarPago } from "@/services/pedidoPublicoService";
import { irAFuera } from "@/utils/navegacion";
import BotonPagar from "./BotonPagar";

vi.mock("@/services/pedidoPublicoService", () => ({ iniciarPago: vi.fn() }));
vi.mock("@/utils/navegacion", () => ({ irAFuera: vi.fn() }));

async function tocarPagar() {
  await act(async () => fireEvent.click(screen.getByRole("button", { name: "Pagar con Mercado Pago" })));
}

describe("BotonPagar", () => {
  beforeEach(() => {
    vi.mocked(iniciarPago).mockReset();
    vi.mocked(irAFuera).mockReset();
  });

  it("pide la URL de pago del pedido y lleva a Mercado Pago", async () => {
    vi.mocked(iniciarPago).mockResolvedValue({ urlPago: "https://mp.test/checkout?pref_id=p1" });
    render(<BotonPagar slugPerfumeria="lumiere" codigo="K7MQ4XHT2P" />);

    await tocarPagar();

    expect(iniciarPago).toHaveBeenCalledWith("lumiere", "K7MQ4XHT2P");
    expect(irAFuera).toHaveBeenCalledWith("https://mp.test/checkout?pref_id=p1");
    // Mientras el navegador sale, el botón no se puede volver a tocar.
    expect(screen.getByRole("button", { name: "Abriendo Mercado Pago…" }).disabled).toBe(true);
  });

  it("si el pedido ya no espera pago lo explica e invita a actualizar", async () => {
    vi.mocked(iniciarPago).mockRejectedValue(new ErrorApi({ status: 409, mensaje: "El pedido ya no se puede pagar" }));
    render(<BotonPagar slugPerfumeria="lumiere" codigo="K7MQ4XHT2P" />);

    await tocarPagar();

    expect(screen.getByRole("alert").textContent).toContain("Actualizá la página");
    expect(irAFuera).not.toHaveBeenCalled();
  });

  it("si Mercado Pago falla muestra el mensaje del backend y deja reintentar", async () => {
    vi.mocked(iniciarPago).mockRejectedValueOnce(
      new ErrorApi({ status: 502, mensaje: "No se pudo iniciar el pago. Intentá de nuevo en unos minutos" }),
    );
    vi.mocked(iniciarPago).mockResolvedValueOnce({ urlPago: "https://mp.test/p1" });
    render(<BotonPagar slugPerfumeria="lumiere" codigo="K7MQ4XHT2P" />);

    await tocarPagar();
    expect(screen.getByRole("alert").textContent).toBe("No se pudo iniciar el pago. Intentá de nuevo en unos minutos");

    await tocarPagar();
    expect(irAFuera).toHaveBeenCalledWith("https://mp.test/p1");
    expect(screen.queryByRole("alert")).toBeNull();
  });
});
