import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import { useSesion } from "@/context/SesionContext";
import PanelProtegidoLayout from "./layout";

const router = { replace: vi.fn() };
vi.mock("next/navigation", () => ({ useRouter: () => router, usePathname: () => "/admin" }));
vi.mock("@/context/SesionContext", () => ({ useSesion: vi.fn() }));

function renderPanel() {
  return render(
    <PanelProtegidoLayout>
      <p>Contenido del panel</p>
    </PanelProtegidoLayout>,
  );
}

describe("protección del panel", () => {
  beforeEach(() => {
    router.replace.mockReset();
  });

  it("sin sesión manda al login y no muestra el panel", () => {
    vi.mocked(useSesion).mockReturnValue({ token: null, cargando: false, cerrarSesion: vi.fn() });

    renderPanel();

    expect(router.replace).toHaveBeenCalledWith("/admin/login");
    expect(screen.queryByText("Contenido del panel")).toBeNull();
    expect(screen.queryByRole("navigation")).toBeNull();
  });

  it("mientras no se sabe si hay sesión no muestra nada ni redirige", () => {
    vi.mocked(useSesion).mockReturnValue({ token: undefined, cargando: true, cerrarSesion: vi.fn() });

    renderPanel();

    expect(router.replace).not.toHaveBeenCalled();
    expect(screen.queryByText("Contenido del panel")).toBeNull();
  });

  it("con sesión muestra el panel y permite cerrarla", () => {
    const cerrarSesion = vi.fn();
    vi.mocked(useSesion).mockReturnValue({ token: "abc", cargando: false, cerrarSesion });

    renderPanel();
    fireEvent.click(screen.getByRole("button", { name: "Cerrar sesión" }));

    expect(screen.getByText("Contenido del panel")).toBeTruthy();
    expect(screen.getByRole("navigation", { name: "Secciones del panel" })).toBeTruthy();
    expect(router.replace).not.toHaveBeenCalled();
    expect(cerrarSesion).toHaveBeenCalled();
  });
});
