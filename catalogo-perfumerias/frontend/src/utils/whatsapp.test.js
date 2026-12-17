import { describe, expect, it } from "vitest";
import { botonWhatsApp, linkWhatsApp, mensajeConsulta } from "./whatsapp";

// Intl separa el signo del número con un espacio que no se corta (U+00A0): se normaliza para comparar.
const normalizar = (texto) => texto.replace(/\s/g, " ");

const producto = {
  nombre: "Sauvage",
  marca: { nombre: "Dior" },
  tipoProducto: { nombre: "EDP" },
  mililitros: 100,
  precio: 189000,
  disponible: true,
};
const sinStock = { ...producto, disponible: false };

const perfumeria = { whatsapp: "5491122334455", comportamientoSinStock: "DESHABILITAR_BOTON" };

describe("mensajeConsulta", () => {
  it("con stock pregunta por el producto completo y su precio", () => {
    expect(normalizar(mensajeConsulta(producto))).toBe(
      "Hola, quisiera consultar por Dior Sauvage EDP 100 ml, precio $ 189.000.",
    );
  });

  it("sin stock pregunta por la reposición, sin precio", () => {
    expect(mensajeConsulta(sinStock)).toBe("Hola, quisiera saber si van a volver a tener Dior Sauvage EDP 100 ml.");
  });
});

describe("linkWhatsApp", () => {
  it("arma el link de wa.me con el mensaje codificado", () => {
    expect(linkWhatsApp("5491122334455", "Hola, ¿precio & stock?")).toBe(
      "https://wa.me/5491122334455?text=Hola%2C%20%C2%BFprecio%20%26%20stock%3F",
    );
  });
});

describe("botonWhatsApp", () => {
  it("sin WhatsApp configurado no hay botón", () => {
    expect(botonWhatsApp({ ...perfumeria, whatsapp: null }, producto)).toBeNull();
    expect(botonWhatsApp({ ...perfumeria, whatsapp: "" }, producto)).toBeNull();
  });

  it("con stock el botón está activo con el link de consulta", () => {
    const boton = botonWhatsApp(perfumeria, producto);

    expect(boton.deshabilitado).toBe(false);
    expect(boton.href).toBe(linkWhatsApp("5491122334455", mensajeConsulta(producto)));
  });

  it("sin stock y DESHABILITAR_BOTON el botón se ve deshabilitado y sin link", () => {
    expect(botonWhatsApp(perfumeria, sinStock)).toEqual({ deshabilitado: true, href: null });
  });

  it("sin stock y MOSTRAR_BOTON el botón sigue activo y pregunta por la reposición", () => {
    const boton = botonWhatsApp({ ...perfumeria, comportamientoSinStock: "MOSTRAR_BOTON" }, sinStock);

    expect(boton.deshabilitado).toBe(false);
    expect(boton.href).toBe(linkWhatsApp("5491122334455", mensajeConsulta(sinStock)));
  });
});
