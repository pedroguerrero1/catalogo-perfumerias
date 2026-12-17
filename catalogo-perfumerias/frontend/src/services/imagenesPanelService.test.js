import { describe, expect, it, vi } from "vitest";
import { quitarImagen, RUTA_LOGO, rutaImagenProducto, subirImagen } from "./imagenesPanelService";

describe("imagenesPanelService", () => {
  it("las rutas son la de la imagen del producto y la del logo, sin id de perfumería", () => {
    expect(rutaImagenProducto(9)).toBe("/api/admin/productos/9/imagen");
    expect(RUTA_LOGO).toBe("/api/admin/perfumeria/logo");
  });

  it("subir manda el archivo en la parte archivo de un FormData", async () => {
    const llamar = vi.fn().mockResolvedValue({ id: 9 });
    const archivo = new File(["x"], "sauvage.jpg", { type: "image/jpeg" });

    await subirImagen(llamar, "/api/admin/productos/9/imagen", archivo);

    const [ruta, opciones] = llamar.mock.calls[0];
    expect(ruta).toBe("/api/admin/productos/9/imagen");
    expect(opciones.metodo).toBe("POST");
    expect(opciones.cuerpo).toBeInstanceOf(FormData);
    expect(opciones.cuerpo.get("archivo")).toBe(archivo);
  });

  it("quitar usa DELETE en la misma ruta", async () => {
    const llamar = vi.fn().mockResolvedValue({ id: 9 });

    await quitarImagen(llamar, RUTA_LOGO);

    expect(llamar).toHaveBeenCalledWith(RUTA_LOGO, { metodo: "DELETE" });
  });
});
