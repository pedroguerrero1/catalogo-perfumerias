import { describe, expect, it } from "vitest";
import { enlaceCoordinarEntrega, horaDe } from "./pedidos";

describe("enlaceCoordinarEntrega", () => {
  it("con el pedido pagado arma el enlace de WhatsApp con el código ya escrito", () => {
    const enlace = enlaceCoordinarEntrega({ codigo: "K7MQ4XHT2P", estado: "PAGADO" }, "5491122334455");

    expect(enlace).toBe(
      "https://wa.me/5491122334455?text=Hola!%20Quiero%20coordinar%20la%20entrega%20del%20pedido%20K7MQ4XHT2P.",
    );
  });

  it("en revisión también: el comprador ya pagó y conviene que escriba", () => {
    expect(enlaceCoordinarEntrega({ codigo: "K7MQ4XHT2P", estado: "REQUIERE_REVISION" }, "5491122334455")).not.toBeNull();
  });

  it("sin pago confirmado o sin WhatsApp cargado no hay enlace", () => {
    for (const estado of ["PENDIENTE_PAGO", "VENCIDO", "CANCELADO", "ENTREGADO", "REEMBOLSADO"]) {
      expect(enlaceCoordinarEntrega({ codigo: "K7MQ4XHT2P", estado }, "5491122334455")).toBeNull();
    }
    expect(enlaceCoordinarEntrega({ codigo: "K7MQ4XHT2P", estado: "PAGADO" }, null)).toBeNull();
  });
});

describe("horaDe", () => {
  it("toma la hora del texto sin convertir de zona", () => {
    expect(horaDe("2026-12-17T17:15:37.871")).toBe("17:15");
    expect(horaDe(null)).toBe("");
  });
});
