import { beforeEach, describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen, within } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import { useSesion } from "@/context/SesionContext";
import ListaProductos from "./ListaProductos";

const router = { push: vi.fn() };
vi.mock("next/navigation", () => ({ useRouter: () => router }));
vi.mock("@/context/SesionContext", () => ({ useSesion: vi.fn() }));

function producto(datos) {
  return {
    id: 1,
    nombre: "Sauvage",
    marca: { id: 5, nombre: "Dior" },
    categoria: { id: 1, nombre: "Perfumes" },
    tipoProducto: { id: 2, nombre: "EDP" },
    mililitros: 100,
    precio: 189000,
    stock: 3,
    activo: true,
    ...datos,
  };
}

function pagina(contenido, { totalElementos = contenido.length, totalPaginas = 1 } = {}) {
  return { contenido, pagina: 0, tamanio: 20, totalElementos, totalPaginas };
}

// GET devuelve `listado`; los PATCH responden con `patch(ruta, cuerpo)`.
function apiFalsa(listado, patch) {
  const llamar = vi.fn(async (ruta, { metodo = "GET", cuerpo } = {}) =>
    metodo === "GET" ? listado : patch(ruta, cuerpo),
  );
  vi.mocked(useSesion).mockReturnValue({ llamarApiConSesion: llamar });
  return llamar;
}

async function renderLista(props = {}) {
  render(<ListaProductos pagina={1} orden="NOMBRE" {...props} />);
  await act(async () => {});
}

function fila(nombre) {
  return screen.getByText(nombre).closest("tr");
}

describe("ListaProductos", () => {
  beforeEach(() => {
    router.push.mockReset();
  });

  it("pide la página y el orden de la URL y muestra los productos", async () => {
    const llamar = apiFalsa(pagina([producto(), producto({ id: 2, nombre: "Bleu", marca: { id: 6, nombre: "Chanel" } })]));

    await renderLista({ pagina: 2, orden: "STOCK_ASC" });

    expect(llamar).toHaveBeenCalledWith("/api/admin/productos?pagina=1&tamanio=20&orden=STOCK_ASC");
    expect(screen.getByText("2 productos")).toBeTruthy();
    expect(within(fila("Dior Sauvage")).getByText("EDP · 100 ml · Perfumes")).toBeTruthy();
    expect(screen.getByLabelText("Precio de Dior Sauvage").value).toBe("189000");
    expect(screen.getByLabelText("Stock de Chanel Bleu").value).toBe("3");
  });

  it("sin productos lo dice", async () => {
    apiFalsa(pagina([]));

    await renderLista();

    expect(screen.getByText("Todavía no cargaste productos.")).toBeTruthy();
  });

  it("una página más allá de la última ofrece volver a la primera, conservando el orden", async () => {
    apiFalsa(pagina([], { totalElementos: 30, totalPaginas: 2 }));

    await renderLista({ pagina: 9, orden: "PRECIO_ASC" });

    expect(screen.getByRole("link", { name: "Ir a la primera" }).getAttribute("href")).toBe(
      "/admin/productos?orden=PRECIO_ASC",
    );
  });

  it("si la carga falla muestra el error", async () => {
    vi.mocked(useSesion).mockReturnValue({
      llamarApiConSesion: vi.fn().mockRejectedValue(new ErrorApi({ status: 0, mensaje: "No se pudo conectar" })),
    });

    await renderLista();

    expect(screen.getByRole("alert").textContent).toBe("No se pudo conectar");
  });

  it("cambiar el orden vuelve a la primera página, y el orden por nombre no va en la URL", async () => {
    apiFalsa(pagina([producto()]));
    await renderLista({ pagina: 3, orden: "STOCK_ASC" });

    fireEvent.change(screen.getByLabelText("Ordenar por"), { target: { value: "PRECIO_DESC" } });
    fireEvent.change(screen.getByLabelText("Ordenar por"), { target: { value: "NOMBRE" } });

    expect(router.push.mock.calls).toEqual([["/admin/productos?orden=PRECIO_DESC"], ["/admin/productos"]]);
  });

  it("la paginación conserva el orden", async () => {
    apiFalsa(pagina([producto()], { totalElementos: 45, totalPaginas: 3 }));

    await renderLista({ pagina: 2, orden: "RECIENTES" });

    expect(screen.getByRole("link", { name: "Siguiente" }).getAttribute("href")).toBe(
      "/admin/productos?orden=RECIENTES&pagina=3",
    );
  });

  describe("búsqueda", () => {
    it("pide la búsqueda de la URL y la muestra en el campo y en el total", async () => {
      const llamar = apiFalsa(pagina([producto()]));

      await renderLista({ buscar: "sauv" });

      expect(llamar).toHaveBeenCalledWith("/api/admin/productos?pagina=0&tamanio=20&orden=NOMBRE&buscar=sauv");
      expect(screen.getByLabelText("Buscar por nombre o marca").value).toBe("sauv");
      expect(screen.getByText("1 producto para «sauv»")).toBeTruthy();
    });

    it("buscar vuelve a la primera página, conserva el orden y saca los espacios", async () => {
      apiFalsa(pagina([producto()]));
      await renderLista({ pagina: 4, orden: "STOCK_ASC" });

      fireEvent.change(screen.getByLabelText("Buscar por nombre o marca"), { target: { value: "  dior " } });
      fireEvent.click(screen.getByRole("button", { name: "Buscar" }));

      expect(router.push).toHaveBeenCalledWith("/admin/productos?orden=STOCK_ASC&buscar=dior");
    });

    it("buscar vacío saca la búsqueda de la URL", async () => {
      apiFalsa(pagina([producto()]));
      await renderLista({ buscar: "dior" });

      fireEvent.change(screen.getByLabelText("Buscar por nombre o marca"), { target: { value: "   " } });
      fireEvent.click(screen.getByRole("button", { name: "Buscar" }));

      expect(router.push).toHaveBeenCalledWith("/admin/productos");
    });

    it("cambiar el orden conserva la búsqueda", async () => {
      apiFalsa(pagina([producto()]));
      await renderLista({ buscar: "dior" });

      fireEvent.change(screen.getByLabelText("Ordenar por"), { target: { value: "PRECIO_ASC" } });

      expect(router.push).toHaveBeenCalledWith("/admin/productos?orden=PRECIO_ASC&buscar=dior");
    });

    it("Limpiar aparece solo con búsqueda y conserva el orden", async () => {
      apiFalsa(pagina([producto()]));
      await renderLista({ orden: "RECIENTES", buscar: "dior" });

      expect(screen.getByRole("link", { name: "Limpiar" }).getAttribute("href")).toBe("/admin/productos?orden=RECIENTES");
    });

    it("sin búsqueda no muestra Limpiar", async () => {
      apiFalsa(pagina([producto()]));

      await renderLista();

      expect(screen.queryByRole("link", { name: "Limpiar" })).toBeNull();
    });

    it("sin resultados lo dice con el texto buscado", async () => {
      apiFalsa(pagina([]));

      await renderLista({ buscar: "xyz" });

      expect(screen.getByText("No hay productos que coincidan con «xyz».")).toBeTruthy();
    });

    it("la paginación conserva la búsqueda", async () => {
      apiFalsa(pagina([producto()], { totalElementos: 45, totalPaginas: 3 }));

      await renderLista({ buscar: "dior" });

      expect(screen.getByRole("link", { name: "Siguiente" }).getAttribute("href")).toBe(
        "/admin/productos?buscar=dior&pagina=2",
      );
    });
  });

  it("un cambio rápido de stock actualiza la fila con lo que devolvió el backend", async () => {
    const llamar = apiFalsa(pagina([producto()]), async (ruta, cuerpo) => producto({ stock: cuerpo.stock }));
    await renderLista();

    const stock = screen.getByLabelText("Stock de Dior Sauvage");
    fireEvent.change(stock, { target: { value: "0" } });
    await act(async () => fireEvent.submit(stock.closest("form")));

    expect(llamar).toHaveBeenCalledWith("/api/admin/productos/1/stock", { metodo: "PATCH", cuerpo: { stock: 0 } });
    expect(within(fila("Dior Sauvage")).getByText("Sin stock")).toBeTruthy();
  });

  it("el precio se guarda como número", async () => {
    const llamar = apiFalsa(pagina([producto()]), async (ruta, cuerpo) => producto({ precio: cuerpo.precio }));
    await renderLista();

    const precio = screen.getByLabelText("Precio de Dior Sauvage");
    fireEvent.change(precio, { target: { value: "195000.50" } });
    await act(async () => fireEvent.submit(precio.closest("form")));

    expect(llamar).toHaveBeenCalledWith("/api/admin/productos/1/precio", {
      metodo: "PATCH",
      cuerpo: { precio: 195000.5 },
    });
    expect(precio.value).toBe("195000.5");
  });

  it("ocultar del catálogo cambia el producto a no visible", async () => {
    const llamar = apiFalsa(pagina([producto()]), async (ruta, cuerpo) => producto({ activo: cuerpo.activo }));
    await renderLista();

    const visible = screen.getByLabelText("Visible en el catálogo: Dior Sauvage");
    await act(async () => fireEvent.click(visible));

    expect(llamar).toHaveBeenCalledWith("/api/admin/productos/1/activo", { metodo: "PATCH", cuerpo: { activo: false } });
    expect(visible.checked).toBe(false);
  });

  it("si cambiar la visibilidad falla, muestra el error y no cambia", async () => {
    apiFalsa(pagina([producto()]), async () => {
      throw new ErrorApi({ status: 0, mensaje: "No se pudo conectar" });
    });
    await renderLista();

    const visible = screen.getByLabelText("Visible en el catálogo: Dior Sauvage");
    await act(async () => fireEvent.click(visible));

    expect(within(fila("Dior Sauvage")).getByRole("alert").textContent).toBe("No se pudo conectar");
    expect(visible.checked).toBe(true);
  });
});
