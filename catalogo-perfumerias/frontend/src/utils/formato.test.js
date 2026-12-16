import { describe, expect, it } from "vitest";
import { formatearPrecio } from "./formato";

// Intl separa el signo del número con un espacio que no se corta (U+00A0): se normaliza para comparar.
const normalizar = (texto) => texto.replace(/\s/g, " ");

describe("formatearPrecio", () => {
  it("usa punto de miles y no muestra centavos en cero", () => {
    expect(normalizar(formatearPrecio(189000))).toBe("$ 189.000");
  });

  it("con centavos muestra siempre dos dígitos", () => {
    expect(normalizar(formatearPrecio(1500.5))).toBe("$ 1.500,50");
    expect(normalizar(formatearPrecio(99.99))).toBe("$ 99,99");
  });
});
