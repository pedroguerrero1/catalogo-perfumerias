import { describe, expect, it, vi } from "vitest";
import { llamarApi } from "./api";
import { iniciarSesion } from "./authService";

vi.mock("./api", () => ({ llamarApi: vi.fn() }));

describe("iniciarSesion", () => {
  it("manda email y contraseña al login y devuelve el token", async () => {
    vi.mocked(llamarApi).mockResolvedValue({ token: "abc.def.ghi" });

    const token = await iniciarSesion("admin@lumiere.test", "demo1234");

    expect(llamarApi).toHaveBeenCalledWith("/api/auth/login", {
      metodo: "POST",
      cuerpo: { email: "admin@lumiere.test", contrasena: "demo1234" },
    });
    expect(token).toBe("abc.def.ghi");
  });
});
