import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import { useSesion } from "@/context/SesionContext";
import FormularioLogin from "./FormularioLogin";

const router = { replace: vi.fn() };
vi.mock("next/navigation", () => ({ useRouter: () => router }));
vi.mock("@/context/SesionContext", () => ({ useSesion: vi.fn() }));

function completarYEnviar(email, contrasena) {
  fireEvent.change(screen.getByLabelText("Email"), { target: { value: email } });
  fireEvent.change(screen.getByLabelText("Contraseña"), { target: { value: contrasena } });
  fireEvent.click(screen.getByRole("button", { name: "Ingresar" }));
}

describe("FormularioLogin", () => {
  let iniciarSesion;

  beforeEach(() => {
    router.replace.mockReset();
    iniciarSesion = vi.fn();
    vi.mocked(useSesion).mockReturnValue({ token: null, iniciarSesion });
  });

  it("manda el email y la contraseña escritos", async () => {
    iniciarSesion.mockResolvedValue();
    render(<FormularioLogin />);

    completarYEnviar("admin@lumiere.test", "demo1234");

    await waitFor(() => expect(iniciarSesion).toHaveBeenCalledWith("admin@lumiere.test", "demo1234"));
  });

  it("mientras espera la respuesta deshabilita el botón, para no mandar dos veces", async () => {
    iniciarSesion.mockReturnValue(new Promise(() => {}));
    render(<FormularioLogin />);

    completarYEnviar("admin@lumiere.test", "demo1234");

    const boton = await screen.findByRole("button", { name: "Ingresando…" });
    expect(boton.disabled).toBe(true);
  });

  it("con credenciales incorrectas muestra el mensaje del backend y permite reintentar", async () => {
    iniciarSesion.mockRejectedValue(new ErrorApi({ status: 401, mensaje: "Email o contraseña incorrectos" }));
    render(<FormularioLogin />);

    completarYEnviar("admin@lumiere.test", "mal");

    expect((await screen.findByRole("alert")).textContent).toBe("Email o contraseña incorrectos");
    expect(screen.getByRole("button", { name: "Ingresar" }).disabled).toBe(false);
    expect(router.replace).not.toHaveBeenCalled();
  });

  it("con un error de validación muestra el mensaje del campo", async () => {
    iniciarSesion.mockRejectedValue(
      new ErrorApi({
        status: 400,
        mensaje: "La petición tiene campos inválidos",
        errores: { email: "El email es obligatorio" },
      }),
    );
    render(<FormularioLogin />);

    completarYEnviar("", "demo1234");

    expect((await screen.findByRole("alert")).textContent).toBe("El email es obligatorio");
  });

  it("con la sesión abierta va al panel", () => {
    vi.mocked(useSesion).mockReturnValue({ token: "abc", iniciarSesion });

    render(<FormularioLogin />);

    expect(router.replace).toHaveBeenCalledWith("/admin");
  });
});
