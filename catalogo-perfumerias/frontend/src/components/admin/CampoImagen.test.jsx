import { afterEach, describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import { useSesion } from "@/context/SesionContext";
import CampoImagen from "./CampoImagen";

vi.mock("@/context/SesionContext", () => ({ useSesion: vi.fn() }));

const RUTA = "/api/admin/productos/9/imagen";
const NUEVA = "https://res.cloudinary.com/nube/image/upload/v2/perfumerias/1/productos/nueva.jpg";
const VIEJA = "https://res.cloudinary.com/nube/image/upload/v1/perfumerias/1/productos/vieja.jpg";

function sesion(llamar) {
  vi.mocked(useSesion).mockReturnValue({ llamarApiConSesion: llamar });
  return llamar;
}

function renderCampo(props = {}) {
  render(<CampoImagen etiqueta="Foto" urlInicial={null} ruta={RUTA} campoUrl="imagenUrl" {...props} />);
}

function archivo(tamanio = 1024, nombre = "sauvage.jpg") {
  const elegido = new File(["x"], nombre, { type: "image/jpeg" });
  Object.defineProperty(elegido, "size", { value: tamanio });
  return elegido;
}

async function elegir(elegido) {
  await act(async () => fireEvent.change(screen.getByLabelText(/imagen/i), { target: { files: [elegido] } }));
}

describe("CampoImagen", () => {
  afterEach(() => vi.restoreAllMocks());

  it("sin imagen lo dice y ofrece subir una", () => {
    sesion(vi.fn());
    renderCampo();

    expect(screen.getByText("Sin imagen")).toBeTruthy();
    expect(screen.getByLabelText("Subir imagen").getAttribute("accept")).toBe("image/jpeg,image/png,image/webp");
    expect(screen.queryByRole("button", { name: "Quitar" })).toBeNull();
  });

  it("con imagen muestra la vista previa recortada como en el catálogo", () => {
    sesion(vi.fn());
    renderCampo({ urlInicial: VIEJA });

    expect(screen.getByRole("img", { name: "Foto actual" }).getAttribute("src")).toContain(
      "/image/upload/c_fill,g_auto,ar_1:1,f_auto,q_auto,w_320/",
    );
    expect(screen.getByLabelText("Cambiar imagen")).toBeTruthy();
  });

  it("al elegir un archivo lo sube como multipart y muestra la imagen nueva", async () => {
    const llamar = sesion(vi.fn(async () => ({ id: 9, imagenUrl: NUEVA })));
    renderCampo();
    const elegido = archivo();

    await elegir(elegido);

    const [ruta, opciones] = llamar.mock.calls[0];
    expect(ruta).toBe(RUTA);
    expect(opciones.metodo).toBe("POST");
    expect(opciones.cuerpo.get("archivo")).toBe(elegido);
    expect(screen.getByRole("img", { name: "Foto actual" }).getAttribute("src")).toContain("nueva.jpg");
    expect(screen.getByRole("status").textContent).toBe("Imagen guardada.");
  });

  it("un archivo de más de 5 MB se avisa sin subirlo", async () => {
    const llamar = sesion(vi.fn());
    renderCampo();

    await elegir(archivo(5 * 1024 * 1024 + 1));

    expect(llamar).not.toHaveBeenCalled();
    expect(screen.getByRole("alert").textContent).toBe("La imagen no puede superar los 5 MB");
  });

  it("si el backend la rechaza muestra su mensaje y deja la imagen que había", async () => {
    sesion(
      vi.fn(async () => {
        throw new ErrorApi({ status: 400, mensaje: "La imagen tiene que ser JPG, PNG o WEBP" });
      }),
    );
    renderCampo({ urlInicial: VIEJA });

    await elegir(archivo(1024, "documento.jpg"));

    expect(screen.getByRole("alert").textContent).toBe("La imagen tiene que ser JPG, PNG o WEBP");
    expect(screen.getByRole("img", { name: "Foto actual" }).getAttribute("src")).toContain("vieja.jpg");
  });

  it("si Cloudinary falla muestra el aviso del backend", async () => {
    sesion(
      vi.fn(async () => {
        throw new ErrorApi({ status: 502, mensaje: "No se pudo guardar la imagen. Intentá de nuevo en unos minutos" });
      }),
    );
    renderCampo();

    await elegir(archivo());

    expect(screen.getByRole("alert").textContent).toBe("No se pudo guardar la imagen. Intentá de nuevo en unos minutos");
  });

  it("quitar pide confirmación, llama a DELETE y vuelve a Sin imagen", async () => {
    vi.spyOn(window, "confirm").mockReturnValue(true);
    const llamar = sesion(vi.fn(async () => ({ id: 9, imagenUrl: null })));
    renderCampo({ urlInicial: VIEJA });

    await act(async () => fireEvent.click(screen.getByRole("button", { name: "Quitar" })));

    expect(llamar).toHaveBeenCalledWith(RUTA, { metodo: "DELETE" });
    expect(screen.getByText("Sin imagen")).toBeTruthy();
    expect(screen.getByRole("status").textContent).toBe("Imagen quitada.");
  });

  it("si no se confirma, no quita nada", async () => {
    vi.spyOn(window, "confirm").mockReturnValue(false);
    const llamar = sesion(vi.fn());
    renderCampo({ urlInicial: VIEJA });

    await act(async () => fireEvent.click(screen.getByRole("button", { name: "Quitar" })));

    expect(llamar).not.toHaveBeenCalled();
    expect(screen.getByRole("img", { name: "Foto actual" })).toBeTruthy();
  });

  it("el logo usa su campo de la respuesta y una vista previa sin recortar", async () => {
    sesion(vi.fn(async () => ({ id: 1, logoUrl: NUEVA })));
    render(
      <CampoImagen etiqueta="Logo" urlInicial={null} ruta="/api/admin/perfumeria/logo" campoUrl="logoUrl" forma="logo" />,
    );

    await elegir(archivo());

    expect(screen.getByRole("img", { name: "Logo actual" }).getAttribute("src")).toContain("/c_fit,h_160,f_auto,q_auto/");
  });
});
