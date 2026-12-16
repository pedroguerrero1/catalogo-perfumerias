import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { act, renderHook } from "@testing-library/react";
import { ErrorApi, llamarApi } from "@/services/api";
import { iniciarSesion as pedirToken } from "@/services/authService";
import { SesionProvider, useSesion } from "./SesionContext";

vi.mock("@/services/api", async (importOriginal) => ({
  ...(await importOriginal()),
  llamarApi: vi.fn(),
}));
vi.mock("@/services/authService", () => ({ iniciarSesion: vi.fn() }));

const CLAVE_TOKEN = "catalogo-perfumerias.token";

function renderSesion() {
  return renderHook(() => useSesion(), { wrapper: SesionProvider });
}

describe("SesionContext", () => {
  beforeEach(() => {
    localStorage.clear();
    vi.mocked(llamarApi).mockReset();
    vi.mocked(pedirToken).mockReset();
  });

  afterEach(() => {
    localStorage.clear();
  });

  it("sin token guardado no hay sesión", () => {
    const { result } = renderSesion();

    expect(result.current.token).toBeNull();
    expect(result.current.cargando).toBe(false);
  });

  it("toma el token que ya estaba guardado (recargar la página no cierra la sesión)", () => {
    localStorage.setItem(CLAVE_TOKEN, "guardado");

    const { result } = renderSesion();

    expect(result.current.token).toBe("guardado");
  });

  it("iniciarSesion guarda el token y lo expone", async () => {
    vi.mocked(pedirToken).mockResolvedValue("nuevo");
    const { result } = renderSesion();

    await act(() => result.current.iniciarSesion("admin@lumiere.test", "demo1234"));

    expect(pedirToken).toHaveBeenCalledWith("admin@lumiere.test", "demo1234");
    expect(result.current.token).toBe("nuevo");
    expect(localStorage.getItem(CLAVE_TOKEN)).toBe("nuevo");
  });

  it("si el login falla no guarda nada y deja pasar el error", async () => {
    vi.mocked(pedirToken).mockRejectedValue(new ErrorApi({ status: 401, mensaje: "Email o contraseña incorrectos" }));
    const { result } = renderSesion();

    await expect(act(() => result.current.iniciarSesion("x@x.test", "mal"))).rejects.toThrow(
      "Email o contraseña incorrectos",
    );
    expect(result.current.token).toBeNull();
    expect(localStorage.getItem(CLAVE_TOKEN)).toBeNull();
  });

  it("cerrarSesion borra el token", () => {
    localStorage.setItem(CLAVE_TOKEN, "guardado");
    const { result } = renderSesion();

    act(() => result.current.cerrarSesion());

    expect(result.current.token).toBeNull();
    expect(localStorage.getItem(CLAVE_TOKEN)).toBeNull();
  });

  it("un cambio hecho en otra pestaña se refleja acá", () => {
    localStorage.setItem(CLAVE_TOKEN, "guardado");
    const { result } = renderSesion();

    // Otra pestaña cerró sesión: el navegador avisa con el evento "storage".
    act(() => {
      localStorage.removeItem(CLAVE_TOKEN);
      window.dispatchEvent(new StorageEvent("storage", { key: CLAVE_TOKEN }));
    });

    expect(result.current.token).toBeNull();
  });

  describe("llamarApiConSesion", () => {
    it("manda el token guardado y respeta las demás opciones", async () => {
      localStorage.setItem(CLAVE_TOKEN, "guardado");
      vi.mocked(llamarApi).mockResolvedValue({ nombre: "Perfumería Lumière" });
      const { result } = renderSesion();

      const datos = await result.current.llamarApiConSesion("/api/admin/marcas", { metodo: "POST", cuerpo: { nombre: "Dior" } });

      expect(llamarApi).toHaveBeenCalledWith("/api/admin/marcas", {
        metodo: "POST",
        cuerpo: { nombre: "Dior" },
        token: "guardado",
      });
      expect(datos).toEqual({ nombre: "Perfumería Lumière" });
    });

    it("un 401 cierra la sesión (token vencido o usuario desactivado)", async () => {
      localStorage.setItem(CLAVE_TOKEN, "vencido");
      vi.mocked(llamarApi).mockRejectedValue(new ErrorApi({ status: 401, mensaje: "Tenés que iniciar sesión" }));
      const { result } = renderSesion();

      await act(() => expect(result.current.llamarApiConSesion("/api/admin/perfumeria")).rejects.toThrow());

      expect(result.current.token).toBeNull();
    });

    it("otro error no cierra la sesión", async () => {
      localStorage.setItem(CLAVE_TOKEN, "guardado");
      vi.mocked(llamarApi).mockRejectedValue(new ErrorApi({ status: 0, mensaje: "Sin conexión" }));
      const { result } = renderSesion();

      await act(() => expect(result.current.llamarApiConSesion("/api/admin/perfumeria")).rejects.toThrow());

      expect(result.current.token).toBe("guardado");
    });
  });

  it("useSesion fuera del provider avisa dónde falta", () => {
    // React también reporta el error por consola: se silencia para no ensuciar la salida.
    vi.spyOn(console, "error").mockImplementation(() => {});

    expect(() => renderHook(() => useSesion())).toThrow(/SesionProvider/);

    vi.mocked(console.error).mockRestore();
  });
});
