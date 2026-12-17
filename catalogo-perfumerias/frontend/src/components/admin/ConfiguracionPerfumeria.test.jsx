import { describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import { useSesion } from "@/context/SesionContext";
import ConfiguracionPerfumeria from "./ConfiguracionPerfumeria";

vi.mock("@/context/SesionContext", () => ({ useSesion: vi.fn() }));

const CONFIGURACION = {
  id: 1,
  slug: "lumiere",
  nombre: "Perfumería Lumière",
  descripcion: "Fragancias de diseñador.",
  logoUrl: null,
  colorPrincipal: "#2B2622",
  whatsapp: "5491122334455",
  instagram: null,
  direccion: null,
  emailContacto: "contacto@lumiere.test",
  seoTitulo: null,
  seoDescripcion: null,
};

// GET devuelve la configuración; PUT responde con `put(cuerpo)`.
function apiFalsa(put = async (cuerpo) => ({ ...CONFIGURACION, ...cuerpo })) {
  const llamar = vi.fn(async (ruta, { metodo = "GET", cuerpo } = {}) => (metodo === "GET" ? CONFIGURACION : put(cuerpo)));
  vi.mocked(useSesion).mockReturnValue({ llamarApiConSesion: llamar });
  return llamar;
}

async function renderPantalla() {
  render(<ConfiguracionPerfumeria />);
  await act(async () => {});
}

async function guardar() {
  await act(async () => fireEvent.click(screen.getByRole("button", { name: "Guardar cambios" })));
}

// La pantalla tiene dos avisos: el de la página y el del recuadro de la imagen (CampoImagen, un fieldset).
const avisoDeLaPagina = () => screen.getAllByRole("status").find((aviso) => !aviso.closest("fieldset"));

describe("ConfiguracionPerfumeria", () => {
  it("ofrece el logo aparte del formulario, en la ruta del logo de la perfumería del usuario", async () => {
    const llamar = apiFalsa();
    await renderPantalla();

    expect(screen.getByRole("group", { name: "Logo" })).toBeTruthy();
    const logo = new File(["x"], "logo.png", { type: "image/png" });
    await act(async () => fireEvent.change(screen.getByLabelText("Subir imagen"), { target: { files: [logo] } }));
    expect(llamar).toHaveBeenCalledWith("/api/admin/perfumeria/logo", expect.objectContaining({ metodo: "POST" }));
  });

  it("carga la configuración en el formulario, con los vacíos como campos vacíos", async () => {
    apiFalsa();

    await renderPantalla();

    expect(screen.getByLabelText("Nombre").value).toBe("Perfumería Lumière");
    expect(screen.getByLabelText("WhatsApp").value).toBe("5491122334455");
    expect(screen.getByLabelText("Instagram").value).toBe("");
    expect(screen.getByRole("link", { name: "Ver catálogo" }).getAttribute("href")).toBe("/lumiere");
  });

  it("guarda todos los campos con PUT, sin mandar la perfumería, y avisa", async () => {
    const llamar = apiFalsa();
    await renderPantalla();

    fireEvent.change(screen.getByLabelText("Instagram"), { target: { value: "lumiere.perfumes" } });
    await guardar();

    expect(llamar).toHaveBeenCalledWith("/api/admin/perfumeria", {
      metodo: "PUT",
      cuerpo: {
        nombre: "Perfumería Lumière",
        descripcion: "Fragancias de diseñador.",
        colorPrincipal: "#2B2622",
        whatsapp: "5491122334455",
        instagram: "lumiere.perfumes",
        direccion: "",
        emailContacto: "contacto@lumiere.test",
        seoTitulo: "",
        seoDescripcion: "",
      },
    });
    expect(avisoDeLaPagina().textContent).toBe("Cambios guardados.");
  });

  it("elegir en el selector de color escribe el color en el campo", async () => {
    apiFalsa();
    await renderPantalla();

    fireEvent.change(screen.getByLabelText("Elegir color principal"), { target: { value: "#c9a227" } });

    expect(screen.getByLabelText("Color principal").value).toBe("#C9A227");
  });

  it("el error de formato del backend va debajo de su campo y no avisa que se guardó", async () => {
    apiFalsa(async () => {
      throw new ErrorApi({
        status: 400,
        mensaje: "La petición tiene campos inválidos",
        errores: { whatsapp: "El WhatsApp tiene que tener solo números, con código de país" },
      });
    });
    await renderPantalla();

    fireEvent.change(screen.getByLabelText("WhatsApp"), { target: { value: "+54 11 2233" } });
    await guardar();

    const whatsapp = screen.getByLabelText("WhatsApp");
    expect(whatsapp.getAttribute("aria-invalid")).toBe("true");
    expect(screen.getByText("El WhatsApp tiene que tener solo números, con código de país")).toBeTruthy();
    expect(avisoDeLaPagina().textContent).toBe("");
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
