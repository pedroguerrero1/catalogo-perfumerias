import { describe, expect, it } from "vitest";
import {
  CAMBIOS_DE_ESTADO,
  ESTADOS_PEDIDO,
  avisoDePagos,
  enlaceCoordinarEntrega,
  fechaHoraDe,
  horaDe,
  leerEstadoPedido,
} from "./pedidos";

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

describe("avisoDePagos", () => {
  const aprobado = { mpPagoId: "1", estado: "APROBADO" };

  it("sin pagos o con un solo pago aprobado no hay nada que revisar", () => {
    expect(avisoDePagos({ estado: "PENDIENTE_PAGO", pagos: [] })).toBeNull();
    expect(avisoDePagos({ estado: "PENDIENTE_PAGO" })).toBeNull();
    expect(avisoDePagos({ estado: "PAGADO", pagos: [{ mpPagoId: "0", estado: "RECHAZADO" }, aprobado] })).toBeNull();
  });

  it("dos pagos aprobados: el comprador pagó dos veces", () => {
    const pedido = { estado: "PAGADO", pagos: [aprobado, { mpPagoId: "2", estado: "APROBADO" }] };

    expect(avisoDePagos(pedido)).toBe(
      "Este pedido tiene 2 pagos aprobados: revisá en Mercado Pago si hay que reembolsar alguno.",
    );
  });

  it("un contracargo de un pedido ya entregado se avisa; si el pedido quedó reembolsado, no", () => {
    const contracargo = [{ mpPagoId: "1", estado: "CONTRACARGO" }];

    expect(avisoDePagos({ estado: "ENTREGADO", pagos: contracargo })).toBe(
      "Se devolvió un pago de este pedido ya entregado: revisalo en Mercado Pago.",
    );
    expect(avisoDePagos({ estado: "REEMBOLSADO", pagos: contracargo })).toBeNull();
  });
});

describe("horaDe", () => {
  it("toma la hora del texto sin convertir de zona", () => {
    expect(horaDe("2026-12-17T17:15:37.871")).toBe("17:15");
    expect(horaDe(null)).toBe("");
  });
});

describe("fechaHoraDe", () => {
  it("da día/mes/año y hora tal como vienen, sin convertir de zona", () => {
    expect(fechaHoraDe("2026-12-17T03:05:37.871")).toBe("17/12/2026 03:05");
    expect(fechaHoraDe(null)).toBe("");
  });
});

describe("leerEstadoPedido", () => {
  it("acepta un estado conocido", () => {
    expect(leerEstadoPedido("PAGADO")).toBe("PAGADO");
  });

  it("ausente, repetido en la URL o inventado lista todos", () => {
    expect(leerEstadoPedido(undefined)).toBe("");
    expect(leerEstadoPedido(["PAGADO", "VENCIDO"])).toBe("");
    expect(leerEstadoPedido("pagado")).toBe("");
    expect(leerEstadoPedido("toString")).toBe("");
  });
});

describe("CAMBIOS_DE_ESTADO", () => {
  it("ofrece solo los cambios que permite el backend", () => {
    const ofrecidos = Object.entries(CAMBIOS_DE_ESTADO).flatMap(([desde, cambios]) =>
      cambios.map(({ destino }) => `${desde}→${destino}`),
    );
    expect(ofrecidos).toEqual(["PENDIENTE_PAGO→CANCELADO", "PAGADO→ENTREGADO", "REQUIERE_REVISION→PAGADO"]);
  });

  it("cada destino es un estado conocido", () => {
    for (const cambios of Object.values(CAMBIOS_DE_ESTADO)) {
      for (const { destino } of cambios) {
        expect(ESTADOS_PEDIDO[destino]).toBeTruthy();
      }
    }
  });
});
