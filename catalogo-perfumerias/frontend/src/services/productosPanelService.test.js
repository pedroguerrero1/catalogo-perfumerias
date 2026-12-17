import { describe, expect, it, vi } from "vitest";
import {
  actualizarProducto,
  cambiarActivo,
  cambiarPrecio,
  cambiarStock,
  crearProducto,
  eliminarProducto,
  rutaListadoProductos,
} from "./productosPanelService";

describe("productosPanelService", () => {
  it("la ruta del listado pasa la página de la URL (desde 1) a la de la API (desde 0)", () => {
    expect(rutaListadoProductos(1, "NOMBRE")).toBe("/api/admin/productos?pagina=0&tamanio=20&orden=NOMBRE");
    expect(rutaListadoProductos(3, "STOCK_ASC")).toBe("/api/admin/productos?pagina=2&tamanio=20&orden=STOCK_ASC");
  });

  it("agrega la búsqueda solo si hay, codificada para la URL", () => {
    expect(rutaListadoProductos(1, "NOMBRE", "")).toBe("/api/admin/productos?pagina=0&tamanio=20&orden=NOMBRE");
    expect(rutaListadoProductos(1, "NOMBRE", "j'adore & co")).toBe(
      "/api/admin/productos?pagina=0&tamanio=20&orden=NOMBRE&buscar=j%27adore+%26+co",
    );
  });

  it("crear, editar y eliminar usan POST, PUT y DELETE", async () => {
    const llamar = vi.fn().mockResolvedValue({});
    const datos = { nombre: "Sauvage" };

    await crearProducto(llamar, datos);
    await actualizarProducto(llamar, 4, datos);
    await eliminarProducto(llamar, 4);

    expect(llamar.mock.calls).toEqual([
      ["/api/admin/productos", { metodo: "POST", cuerpo: datos }],
      ["/api/admin/productos/4", { metodo: "PUT", cuerpo: datos }],
      ["/api/admin/productos/4", { metodo: "DELETE" }],
    ]);
  });

  it("cada cambio rápido hace PATCH a su ruta con un solo dato", async () => {
    const llamar = vi.fn().mockResolvedValue({});

    await cambiarStock(llamar, 4, 12);
    await cambiarPrecio(llamar, 4, 1500.5);
    await cambiarActivo(llamar, 4, false);

    expect(llamar.mock.calls).toEqual([
      ["/api/admin/productos/4/stock", { metodo: "PATCH", cuerpo: { stock: 12 } }],
      ["/api/admin/productos/4/precio", { metodo: "PATCH", cuerpo: { precio: 1500.5 } }],
      ["/api/admin/productos/4/activo", { metodo: "PATCH", cuerpo: { activo: false } }],
    ]);
  });
});
