import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ErrorApi, llamarApi, llamarApiSiExiste } from "./api";

// Respuesta JSON como la que manda Spring.
function respuestaJson(cuerpo, status = 200, tipo = "application/json") {
  return new Response(JSON.stringify(cuerpo), { status, headers: { "Content-Type": tipo } });
}

// Ejecuta la llamada y devuelve el error que lanzó (falla si no lanzó nada).
async function errorDe(promesa) {
  try {
    await promesa;
  } catch (error) {
    return error;
  }
  throw new Error("Se esperaba un error y la llamada terminó bien");
}

describe("llamarApi", () => {
  let fetchFalso;

  beforeEach(() => {
    fetchFalso = vi.fn();
    vi.stubGlobal("fetch", fetchFalso);
    vi.stubEnv("NEXT_PUBLIC_API_URL", "http://navegador.test");
    vi.stubEnv("API_URL", "http://servidor.test");
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.unstubAllEnvs();
  });

  describe("URL de la API", () => {
    it("en el navegador usa NEXT_PUBLIC_API_URL", async () => {
      fetchFalso.mockResolvedValue(respuestaJson({ nombre: "Lumière" }));

      await llamarApi("/api/publico/lumiere");

      expect(fetchFalso.mock.calls[0][0]).toBe("http://navegador.test/api/publico/lumiere");
    });

    it("en el servidor de Next usa API_URL", async () => {
      vi.stubGlobal("window", undefined);
      fetchFalso.mockResolvedValue(respuestaJson({}));

      await llamarApi("/api/publico/lumiere");

      expect(fetchFalso.mock.calls[0][0]).toBe("http://servidor.test/api/publico/lumiere");
    });

    it("ignora la barra final de la variable", async () => {
      vi.stubEnv("NEXT_PUBLIC_API_URL", "http://navegador.test/");
      fetchFalso.mockResolvedValue(respuestaJson({}));

      await llamarApi("/api/admin/marcas");

      expect(fetchFalso.mock.calls[0][0]).toBe("http://navegador.test/api/admin/marcas");
    });

    it("sin la variable falla avisando cuál falta, sin llamar a la API", async () => {
      vi.stubEnv("NEXT_PUBLIC_API_URL", "");

      const error = await errorDe(llamarApi("/api/admin/marcas"));

      expect(error).not.toBeInstanceOf(ErrorApi);
      expect(error.message).toContain("NEXT_PUBLIC_API_URL");
      expect(fetchFalso).not.toHaveBeenCalled();
    });
  });

  describe("petición", () => {
    it("un GET pide JSON, sin cuerpo y sin caché", async () => {
      fetchFalso.mockResolvedValue(respuestaJson({}));

      await llamarApi("/api/publico/lumiere");

      const opciones = fetchFalso.mock.calls[0][1];
      expect(opciones.method).toBe("GET");
      expect(opciones.headers).toEqual({ Accept: "application/json" });
      expect(opciones.body).toBeUndefined();
      expect(opciones.cache).toBe("no-store");
    });

    it("con cuerpo lo manda como JSON con el método indicado", async () => {
      fetchFalso.mockResolvedValue(respuestaJson({ id: 1 }, 201));

      await llamarApi("/api/admin/marcas", { metodo: "POST", cuerpo: { nombre: "Dior" } });

      const opciones = fetchFalso.mock.calls[0][1];
      expect(opciones.method).toBe("POST");
      expect(opciones.headers["Content-Type"]).toBe("application/json");
      expect(opciones.body).toBe('{"nombre":"Dior"}');
    });

    it("un FormData se manda tal cual y sin Content-Type, para que el navegador ponga el de multipart", async () => {
      fetchFalso.mockResolvedValue(respuestaJson({ id: 1 }));
      const formulario = new FormData();
      formulario.append("archivo", new Blob(["imagen"], { type: "image/png" }), "logo.png");

      await llamarApi("/api/admin/perfumeria/logo", { metodo: "POST", cuerpo: formulario });

      const opciones = fetchFalso.mock.calls[0][1];
      expect(opciones.body).toBe(formulario);
      expect(opciones.headers["Content-Type"]).toBeUndefined();
    });

    it("con token agrega el header Authorization", async () => {
      fetchFalso.mockResolvedValue(respuestaJson([]));

      await llamarApi("/api/admin/marcas", { token: "abc.def.ghi" });

      expect(fetchFalso.mock.calls[0][1].headers.Authorization).toBe("Bearer abc.def.ghi");
    });
  });

  describe("respuesta correcta", () => {
    it("devuelve el JSON", async () => {
      fetchFalso.mockResolvedValue(respuestaJson({ nombre: "Lumière" }));

      const datos = await llamarApi("/api/publico/lumiere");

      expect(datos).toEqual({ nombre: "Lumière" });
    });

    it("un 204 devuelve null", async () => {
      fetchFalso.mockResolvedValue(new Response(null, { status: 204 }));

      const datos = await llamarApi("/api/admin/marcas/1", { metodo: "DELETE", token: "t" });

      expect(datos).toBeNull();
    });
  });

  describe("errores", () => {
    it("un ProblemDetail de validación llega como ErrorApi con el detalle y los errores por campo", async () => {
      fetchFalso.mockResolvedValue(
        respuestaJson(
          {
            title: "Bad Request",
            status: 400,
            detail: "Hay datos inválidos",
            errores: { nombre: "no debe estar vacío" },
          },
          400,
          "application/problem+json",
        ),
      );

      const error = await errorDe(llamarApi("/api/admin/marcas", { metodo: "POST", cuerpo: {} }));

      expect(error).toBeInstanceOf(ErrorApi);
      expect(error.status).toBe(400);
      expect(error.message).toBe("Hay datos inválidos");
      expect(error.errores).toEqual({ nombre: "no debe estar vacío" });
    });

    it("sin detail usa el title y deja los errores vacíos", async () => {
      fetchFalso.mockResolvedValue(
        respuestaJson({ title: "Not Found", status: 404 }, 404, "application/problem+json"),
      );

      const error = await errorDe(llamarApi("/api/publico/no-existe"));

      expect(error.status).toBe(404);
      expect(error.message).toBe("Not Found");
      expect(error.errores).toEqual({});
    });

    it("una respuesta de error que no es JSON llega con un mensaje genérico", async () => {
      fetchFalso.mockResolvedValue(new Response("<html>Bad Gateway</html>", { status: 502 }));

      const error = await errorDe(llamarApi("/api/publico/lumiere"));

      expect(error).toBeInstanceOf(ErrorApi);
      expect(error.status).toBe(502);
      expect(error.message).toMatch(/error inesperado/i);
    });

    it("si no hay conexión llega como ErrorApi con status 0", async () => {
      fetchFalso.mockRejectedValue(new TypeError("fetch failed"));

      const error = await errorDe(llamarApi("/api/publico/lumiere"));

      expect(error).toBeInstanceOf(ErrorApi);
      expect(error.status).toBe(0);
      expect(error.message).toMatch(/no se pudo conectar/i);
    });
  });
});

describe("llamarApiSiExiste", () => {
  beforeEach(() => {
    vi.stubGlobal("fetch", vi.fn());
    vi.stubEnv("NEXT_PUBLIC_API_URL", "http://navegador.test");
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.unstubAllEnvs();
  });

  it("devuelve el JSON si existe", async () => {
    vi.mocked(fetch).mockResolvedValue(respuestaJson({ slug: "lumiere" }));

    expect(await llamarApiSiExiste("/api/publico/lumiere")).toEqual({ slug: "lumiere" });
  });

  it("si la API responde 404 devuelve null", async () => {
    vi.mocked(fetch).mockResolvedValue(respuestaJson({ detail: "Perfumería no encontrada: x" }, 404));

    expect(await llamarApiSiExiste("/api/publico/x")).toBeNull();
  });

  it("un error que no es 404 se propaga: no se confunde con un recurso inexistente", async () => {
    vi.mocked(fetch).mockRejectedValue(new TypeError("fetch failed"));

    const error = await errorDe(llamarApiSiExiste("/api/publico/lumiere"));

    expect(error.status).toBe(0);
  });
});
