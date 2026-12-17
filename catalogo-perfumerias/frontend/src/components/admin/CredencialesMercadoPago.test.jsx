import { describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import { useSesion } from "@/context/SesionContext";
import CredencialesMercadoPago from "./CredencialesMercadoPago";

vi.mock("@/context/SesionContext", () => ({ useSesion: vi.fn() }));

const SIN_CONFIGURAR = { configurado: false, modo: null, activo: false };
const ACTIVAS_EN_PRUEBA = { configurado: true, modo: "PRUEBA", activo: true };

// GET devuelve `estado`; PUT responde con `put(cuerpo)` y, si sale bien, el GET siguiente devuelve lo guardado.
function apiFalsa(estado, put = async (cuerpo) => ({ configurado: true, modo: cuerpo.modo, activo: cuerpo.activo })) {
  let actual = estado;
  const llamar = vi.fn(async (ruta, { metodo = "GET", cuerpo } = {}) => {
    if (metodo === "GET") {
      return actual;
    }
    actual = await put(cuerpo);
    return actual;
  });
  vi.mocked(useSesion).mockReturnValue({ llamarApiConSesion: llamar });
  return llamar;
}

async function renderPantalla() {
  render(<CredencialesMercadoPago />);
  await act(async () => {});
}

async function guardar() {
  await act(async () => fireEvent.click(screen.getByRole("button", { name: "Guardar cambios" })));
}

describe("CredencialesMercadoPago", () => {
  it("sin credenciales avisa que el catálogo es una vitrina y arranca con todo vacío", async () => {
    apiFalsa(SIN_CONFIGURAR);
    await renderPantalla();

    expect(screen.getByText(/Todavía no cargaste las credenciales/)).toBeTruthy();
    expect(screen.getByLabelText("Access token").value).toBe("");
    expect(screen.getByLabelText("Secreto del webhook").value).toBe("");
    expect(screen.getByLabelText("Modo").value).toBe("");
    expect(screen.getByLabelText("Activar los pagos en el catálogo").checked).toBe(false);
  });

  it("los secretos son campos de contraseña que el navegador no completa", async () => {
    apiFalsa(SIN_CONFIGURAR);
    await renderPantalla();

    for (const etiqueta of ["Access token", "Secreto del webhook"]) {
      const campo = screen.getByLabelText(etiqueta);
      expect(campo.getAttribute("type")).toBe("password");
      expect(campo.getAttribute("autocomplete")).toBe("new-password");
    }
  });

  it("con credenciales guardadas muestra el modo y si están activas, sin los secretos", async () => {
    apiFalsa(ACTIVAS_EN_PRUEBA);
    await renderPantalla();

    expect(screen.getByText(/Activo en modo prueba/)).toBeTruthy();
    expect(screen.getByLabelText("Modo").value).toBe("PRUEBA");
    expect(screen.getByLabelText("Activar los pagos en el catálogo").checked).toBe(true);
    expect(screen.getByLabelText("Access token").value).toBe("");
    expect(screen.getAllByText(/dejalo vacío para no cambiarlo/)).toHaveLength(2);
  });

  it("guarda con PUT, sin mandar la perfumería, avisa y vacía los secretos de la pantalla", async () => {
    const llamar = apiFalsa(SIN_CONFIGURAR);
    await renderPantalla();

    fireEvent.change(screen.getByLabelText("Access token"), { target: { value: "APP_USR-token" } });
    fireEvent.change(screen.getByLabelText("Secreto del webhook"), { target: { value: "secreto" } });
    fireEvent.change(screen.getByLabelText("Modo"), { target: { value: "PRODUCCION" } });
    fireEvent.click(screen.getByLabelText("Activar los pagos en el catálogo"));
    await guardar();

    expect(llamar).toHaveBeenCalledWith("/api/admin/mercadopago", {
      metodo: "PUT",
      cuerpo: { accessToken: "APP_USR-token", webhookSecret: "secreto", modo: "PRODUCCION", activo: true },
    });
    expect(screen.getByText("Cambios guardados.")).toBeTruthy();
    expect(screen.getByText(/Activo en modo producción/)).toBeTruthy();
    expect(screen.getByLabelText("Access token").value).toBe("");
    expect(screen.getByLabelText("Secreto del webhook").value).toBe("");
  });

  it("sin elegir modo manda null y muestra el error del backend en el campo", async () => {
    const llamar = apiFalsa(SIN_CONFIGURAR, async () => {
      throw new ErrorApi({
        status: 400,
        mensaje: "La petición tiene campos inválidos",
        errores: { modo: "El modo es obligatorio" },
      });
    });
    await renderPantalla();

    await guardar();

    expect(llamar).toHaveBeenLastCalledWith("/api/admin/mercadopago", {
      metodo: "PUT",
      cuerpo: { accessToken: "", webhookSecret: "", modo: null, activo: false },
    });
    expect(screen.getByLabelText("Modo").getAttribute("aria-invalid")).toBe("true");
    expect(screen.getByText("El modo es obligatorio")).toBeTruthy();
    expect(screen.queryByText("Cambios guardados.")).toBeNull();
  });

  it("si la carga falla muestra el error y no el formulario", async () => {
    vi.mocked(useSesion).mockReturnValue({
      llamarApiConSesion: vi.fn().mockRejectedValue(new ErrorApi({ status: 0, mensaje: "No se pudo conectar" })),
    });

    await renderPantalla();

    expect(screen.getByRole("alert").textContent).toBe("No se pudo conectar");
    expect(screen.queryByRole("button", { name: "Guardar cambios" })).toBeNull();
  });
});
