import { describe, expect, it } from "vitest";
import { render, screen, within } from "@testing-library/react";
import PagosPedido from "./PagosPedido";

function pago(datos) {
  return {
    mpPagoId: "123456789",
    estado: "APROBADO",
    estadoDetalle: "accredited",
    monto: 378000,
    medioPago: "visa",
    aprobadoEn: "2026-12-17T17:35:00",
    creadoEn: "2026-12-17T17:34:10",
    ...datos,
  };
}

describe("PagosPedido", () => {
  it("sin pagos lo dice, sin avisos", () => {
    render(<PagosPedido pedido={{ estado: "PENDIENTE_PAGO", pagos: [] }} />);

    expect(screen.getByText("Todavía no hay pagos de Mercado Pago para este pedido.")).toBeTruthy();
    expect(screen.queryByRole("alert")).toBeNull();
  });

  it("muestra cada pago con su estado, medio, número de operación y monto", () => {
    const rechazado = pago({
      mpPagoId: "111",
      estado: "RECHAZADO",
      estadoDetalle: "cc_rejected_insufficient_amount",
      aprobadoEn: null,
      creadoEn: "2026-12-17T17:30:00",
    });

    render(<PagosPedido pedido={{ estado: "PAGADO", pagos: [rechazado, pago()] }} />);

    const [primero, segundo] = screen.getAllByRole("listitem");
    // Un rechazo muestra su motivo y la hora en que llegó; el aprobado, la hora de aprobación.
    expect(within(primero).getByText(/^Rechazado · visa/)).toBeTruthy();
    expect(within(primero).getByText("Operación 111 · 17/12/2026 17:30 · cc_rejected_insufficient_amount")).toBeTruthy();
    expect(within(segundo).getByText("Operación 123456789 · 17/12/2026 17:35")).toBeTruthy();
    expect(within(segundo).getByText(/378\.000/)).toBeTruthy();
    expect(screen.queryByRole("alert")).toBeNull();
  });

  it("dos pagos aprobados se avisan para reembolsar uno", () => {
    render(<PagosPedido pedido={{ estado: "PAGADO", pagos: [pago({ mpPagoId: "1" }), pago({ mpPagoId: "2" })] }} />);

    expect(screen.getByRole("alert").textContent).toBe(
      "Este pedido tiene 2 pagos aprobados: revisá en Mercado Pago si hay que reembolsar alguno.",
    );
  });
});
