import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import PaginaCarrito from "./page";

vi.mock("@/services/perfumeriaPublicaService", () => ({ obtenerPerfumeriaPublica: vi.fn() }));
// El carrito tiene sus propios tests: acá solo importa si se muestra o no.
vi.mock("@/components/catalogo/Carrito", () => ({
  default: ({ slugPerfumeria }) => <p>Carrito de {slugPerfumeria}</p>,
}));
vi.mock("next/navigation", () => ({
  notFound: vi.fn(() => {
    throw new Error("NEXT_NOT_FOUND");
  }),
}));

const LUMIERE = { slug: "lumiere", nombre: "Perfumería Lumière", pagosHabilitados: true };
const props = () => ({ params: Promise.resolve({ slug: "lumiere" }) });

describe("página del carrito", () => {
  beforeEach(() => {
    vi.mocked(obtenerPerfumeriaPublica).mockReset();
  });

  it("con pagos habilitados muestra el carrito", async () => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(LUMIERE);

    render(await PaginaCarrito(props()));

    expect(screen.getByText("Carrito de lumiere")).toBeTruthy();
  });

  it("sin pagos habilitados avisa que no hay compra online y lleva a los productos (D-036)", async () => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue({ ...LUMIERE, pagosHabilitados: false });

    render(await PaginaCarrito(props()));

    expect(screen.queryByText("Carrito de lumiere")).toBeNull();
    expect(screen.getByText(/no tiene compras online/)).toBeTruthy();
    expect(screen.getByRole("link", { name: "Ver los productos" }).getAttribute("href")).toBe("/lumiere");
  });

  it("si la perfumería no existe responde 404", async () => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(null);

    await expect(PaginaCarrito(props())).rejects.toThrow("NEXT_NOT_FOUND");
  });
});
