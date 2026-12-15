import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import InicioPerfumeria from "./page";

vi.mock("@/services/perfumeriaPublicaService", () => ({ obtenerPerfumeriaPublica: vi.fn() }));
vi.mock("next/navigation", () => ({
  notFound: vi.fn(() => {
    throw new Error("NEXT_NOT_FOUND");
  }),
}));

const paramsDe = (slug) => Promise.resolve({ slug });

describe("inicio de la perfumería", () => {
  beforeEach(() => {
    vi.mocked(obtenerPerfumeriaPublica).mockReset();
  });

  it("muestra el nombre y la descripción", async () => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue({
      nombre: "Perfumería Lumière",
      descripcion: "Perfumes importados y decants de diseñador.",
    });

    render(await InicioPerfumeria({ params: paramsDe("lumiere") }));

    expect(screen.getByRole("heading", { level: 1 }).textContent).toBe("Perfumería Lumière");
    expect(screen.getByText("Perfumes importados y decants de diseñador.")).toBeTruthy();
  });

  // Next renderiza el layout y la página en paralelo: la página no puede contar con que el layout ya cortó.
  it("si la perfumería no existe responde 404 por su cuenta", async () => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(null);

    await expect(InicioPerfumeria({ params: paramsDe("no-existe") })).rejects.toThrow("NEXT_NOT_FOUND");
  });
});
