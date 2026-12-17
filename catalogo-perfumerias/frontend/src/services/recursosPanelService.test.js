import { describe, expect, it, vi } from "vitest";
import { actualizarRecurso, crearRecurso, eliminarRecurso, RUTAS_PANEL } from "./recursosPanelService";

describe("recursosPanelService", () => {
  it("crear hace POST a la ruta base con los datos", async () => {
    const llamar = vi.fn().mockResolvedValue({ id: 7, nombre: "Dior" });

    const creada = await crearRecurso(llamar, RUTAS_PANEL.marcas, { nombre: "Dior" });

    expect(llamar).toHaveBeenCalledWith("/api/admin/marcas", { metodo: "POST", cuerpo: { nombre: "Dior" } });
    expect(creada).toEqual({ id: 7, nombre: "Dior" });
  });

  it("actualizar hace PUT a ruta/{id}", async () => {
    const llamar = vi.fn().mockResolvedValue({});

    await actualizarRecurso(llamar, RUTAS_PANEL.tiposProducto, 3, { nombre: "EDT" });

    expect(llamar).toHaveBeenCalledWith("/api/admin/tipos-producto/3", { metodo: "PUT", cuerpo: { nombre: "EDT" } });
  });

  it("eliminar hace DELETE a ruta/{id}, sin cuerpo", async () => {
    const llamar = vi.fn().mockResolvedValue(null);

    await eliminarRecurso(llamar, RUTAS_PANEL.marcas, 5);

    expect(llamar).toHaveBeenCalledWith("/api/admin/marcas/5", { metodo: "DELETE" });
  });
});
