import { describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import { useSesion } from "@/context/SesionContext";
import InicioPanel from "./InicioPanel";

vi.mock("@/context/SesionContext", () => ({ useSesion: vi.fn() }));

describe("InicioPanel", () => {
  it("muestra la perfumería del usuario, pedida con la sesión", async () => {
    const llamarApiConSesion = vi.fn().mockResolvedValue({ nombre: "Perfumería Lumière" });
    vi.mocked(useSesion).mockReturnValue({ llamarApiConSesion });

    render(<InicioPanel />);

    expect(await screen.findByText("Perfumería Lumière")).toBeTruthy();
    expect(llamarApiConSesion).toHaveBeenCalledWith("/api/admin/perfumeria");
  });

  it("si la API falla muestra el mensaje", async () => {
    const llamarApiConSesion = vi.fn().mockRejectedValue(new ErrorApi({ status: 0, mensaje: "No se pudo conectar" }));
    vi.mocked(useSesion).mockReturnValue({ llamarApiConSesion });

    render(<InicioPanel />);

    expect((await screen.findByRole("alert")).textContent).toBe("No se pudo conectar");
  });
});
