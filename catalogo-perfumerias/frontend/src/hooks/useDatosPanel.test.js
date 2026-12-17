import { describe, expect, it, vi } from "vitest";
import { act, renderHook, waitFor } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import { useSesion } from "@/context/SesionContext";
import { useDatosPanel } from "./useDatosPanel";

vi.mock("@/context/SesionContext", () => ({ useSesion: vi.fn() }));

// Promesa que el test resuelve cuando quiere, para controlar el orden de las respuestas.
function respuestaPendiente() {
  let resolver;
  const promesa = new Promise((resolve) => {
    resolver = resolve;
  });
  return { promesa, resolver };
}

function usarSesionCon(llamarApiConSesion) {
  vi.mocked(useSesion).mockReturnValue({ llamarApiConSesion });
}

describe("useDatosPanel", () => {
  it("pide la ruta con la sesión y devuelve los datos", async () => {
    const llamarApiConSesion = vi.fn().mockResolvedValue([{ id: 1, nombre: "Dior" }]);
    usarSesionCon(llamarApiConSesion);

    const { result } = renderHook(() => useDatosPanel("/api/admin/marcas"));

    expect(result.current.cargando).toBe(true);
    await waitFor(() => expect(result.current.cargando).toBe(false));
    expect(result.current.datos).toEqual([{ id: 1, nombre: "Dior" }]);
    expect(result.current.error).toBeNull();
    expect(llamarApiConSesion).toHaveBeenCalledWith("/api/admin/marcas");
  });

  it("con ruta null no pide nada y no está cargando", () => {
    const llamarApiConSesion = vi.fn();
    usarSesionCon(llamarApiConSesion);

    const { result } = renderHook(() => useDatosPanel(null));

    expect(result.current).toMatchObject({ datos: null, error: null, cargando: false });
    expect(llamarApiConSesion).not.toHaveBeenCalled();
  });

  it("si la API falla devuelve el error", async () => {
    const error = new ErrorApi({ status: 500, mensaje: "Ocurrió un error" });
    usarSesionCon(vi.fn().mockRejectedValue(error));

    const { result } = renderHook(() => useDatosPanel("/api/admin/marcas"));

    await waitFor(() => expect(result.current.cargando).toBe(false));
    expect(result.current.error).toBe(error);
    expect(result.current.datos).toBeNull();
  });

  it("recargar vuelve a pedir y mantiene los datos anteriores mientras tanto", async () => {
    const segunda = respuestaPendiente();
    const llamarApiConSesion = vi.fn().mockResolvedValueOnce(["vieja"]).mockReturnValueOnce(segunda.promesa);
    usarSesionCon(llamarApiConSesion);

    const { result } = renderHook(() => useDatosPanel("/api/admin/marcas"));
    await waitFor(() => expect(result.current.datos).toEqual(["vieja"]));

    act(() => result.current.recargar());

    expect(result.current.cargando).toBe(true);
    expect(result.current.datos).toEqual(["vieja"]);

    await act(async () => segunda.resolver(["nueva"]));
    expect(result.current.datos).toEqual(["nueva"]);
    expect(result.current.cargando).toBe(false);
    expect(llamarApiConSesion).toHaveBeenCalledTimes(2);
  });

  it("descarta la respuesta de una ruta anterior que llega tarde", async () => {
    const pagina1 = respuestaPendiente();
    const pagina2 = respuestaPendiente();
    const llamarApiConSesion = vi.fn((ruta) => (ruta.endsWith("pagina=0") ? pagina1.promesa : pagina2.promesa));
    usarSesionCon(llamarApiConSesion);

    const { result, rerender } = renderHook(({ ruta }) => useDatosPanel(ruta), {
      initialProps: { ruta: "/api/admin/productos?pagina=0" },
    });
    rerender({ ruta: "/api/admin/productos?pagina=1" });

    // Llega primero la página 2 y después, tarde, la 1: tiene que quedar la 2.
    await act(async () => pagina2.resolver("página 2"));
    await act(async () => pagina1.resolver("página 1"));

    expect(result.current.datos).toBe("página 2");
    expect(result.current.cargando).toBe(false);
  });
});
