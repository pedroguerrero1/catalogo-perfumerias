import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import { useSesion } from "@/context/SesionContext";
import EditorProducto from "./EditorProducto";

const router = { push: vi.fn(), replace: vi.fn() };
vi.mock("next/navigation", () => ({ useRouter: () => router }));
vi.mock("@/context/SesionContext", () => ({ useSesion: vi.fn() }));

const OPCIONES = {
  "/api/admin/marcas": [{ id: 5, nombre: "Dior" }],
  "/api/admin/categorias": [{ id: 1, nombre: "Perfumes", slug: "perfumes", descripcion: null }],
  "/api/admin/tipos-producto": [{ id: 2, nombre: "EDP" }],
};

const SAUVAGE = {
  id: 9,
  nombre: "Sauvage",
  marca: { id: 5, nombre: "Dior" },
  categoria: { id: 1, nombre: "Perfumes" },
  tipoProducto: { id: 2, nombre: "EDP" },
  genero: "HOMBRE",
  mililitros: 100,
  precio: 189000,
  stock: 3,
  activo: true,
  descripcion: null,
  notasSalida: null,
  notasCorazon: null,
  notasFondo: null,
};

// API falsa: los GET salen de `gets` (las opciones más lo que agregue cada test);
// POST, PUT y DELETE responden con `acciones[metodo](cuerpo)`.
function apiFalsa({ gets = {}, acciones = {} } = {}) {
  const respuestas = { ...OPCIONES, ...gets };
  const llamar = vi.fn(async (ruta, { metodo = "GET", cuerpo } = {}) => {
    if (metodo !== "GET") {
      return acciones[metodo](cuerpo);
    }
    const respuesta = respuestas[ruta];
    if (respuesta instanceof Error) {
      throw respuesta;
    }
    return respuesta;
  });
  vi.mocked(useSesion).mockReturnValue({ llamarApiConSesion: llamar });
  return llamar;
}

async function renderEditor(props = {}) {
  render(<EditorProducto {...props} />);
  await act(async () => {});
}

function completar(etiqueta, valor) {
  fireEvent.change(screen.getByLabelText(etiqueta), { target: { value: valor } });
}

// La pantalla tiene dos avisos: el de la página y el del recuadro de la imagen (CampoImagen, un fieldset).
const avisoDeLaPagina = () => screen.getAllByRole("status").find((aviso) => !aviso.closest("fieldset"));

describe("EditorProducto", () => {
  beforeEach(() => {
    router.push.mockReset();
    router.replace.mockReset();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  describe("crear", () => {
    it("manda el producto completo y lleva a su edición avisando que se creó", async () => {
      const llamar = apiFalsa({ acciones: { POST: async () => ({ ...SAUVAGE, id: 30 }) } });
      await renderEditor();

      expect(screen.getByRole("heading", { name: "Nuevo producto" })).toBeTruthy();
      completar("Nombre", "Sauvage");
      completar("Marca", "5");
      completar("Categoría", "1");
      completar("Tipo de producto", "2");
      completar("Género", "HOMBRE");
      completar("Mililitros", "100");
      completar("Precio", "189000");
      completar("Stock", "3");
      await act(async () => fireEvent.click(screen.getByRole("button", { name: "Crear producto" })));

      expect(llamar).toHaveBeenCalledWith("/api/admin/productos", {
        metodo: "POST",
        cuerpo: {
          nombre: "Sauvage",
          marcaId: 5,
          categoriaId: 1,
          tipoProductoId: 2,
          genero: "HOMBRE",
          mililitros: 100,
          precio: 189000,
          stock: 3,
          descripcion: "",
          notasSalida: "",
          notasCorazon: "",
          notasFondo: "",
        },
      });
      expect(router.replace).toHaveBeenCalledWith("/admin/productos/30?creado=1");
    });

    it("los errores de validación del backend van debajo de cada campo", async () => {
      const error = new ErrorApi({
        status: 400,
        mensaje: "La petición tiene campos inválidos",
        errores: { nombre: "El nombre es obligatorio", marcaId: "La marca es obligatoria" },
      });
      apiFalsa({
        acciones: {
          POST: async () => {
            throw error;
          },
        },
      });
      await renderEditor();

      await act(async () => fireEvent.click(screen.getByRole("button", { name: "Crear producto" })));

      expect(screen.getByLabelText("Nombre").getAttribute("aria-invalid")).toBe("true");
      expect(screen.getByText("La marca es obligatoria")).toBeTruthy();
      expect(screen.queryByRole("alert")).toBeNull();
      expect(router.replace).not.toHaveBeenCalled();
    });

    it("sin marcas, categorías o tipos explica qué falta en vez de mostrar el formulario", async () => {
      apiFalsa({ gets: { "/api/admin/tipos-producto": [] } });

      await renderEditor();

      expect(screen.queryByRole("button", { name: "Crear producto" })).toBeNull();
      expect(screen.getByRole("link", { name: "tipo de producto" }).getAttribute("href")).toBe("/admin/tipos-producto");
    });
  });

  it("al crear no ofrece la foto todavía: se sube cuando el producto ya existe", async () => {
    apiFalsa();

    await renderEditor();

    expect(screen.queryByRole("group", { name: "Foto" })).toBeNull();
    expect(screen.getByText("La foto se sube después de crear el producto.")).toBeTruthy();
  });

  describe("editar", () => {
    it("ofrece subir la foto a la ruta de ese producto", async () => {
      const llamar = apiFalsa({ gets: { "/api/admin/productos/9": SAUVAGE } });

      await renderEditor({ id: "9" });

      expect(screen.getByRole("group", { name: "Foto" })).toBeTruthy();
      const foto = new File(["x"], "sauvage.jpg", { type: "image/jpeg" });
      await act(async () => fireEvent.change(screen.getByLabelText("Subir imagen"), { target: { files: [foto] } }));
      expect(llamar).toHaveBeenCalledWith("/api/admin/productos/9/imagen", expect.objectContaining({ metodo: "POST" }));
    });

    it("carga el producto en el formulario y avisa si se acaba de crear", async () => {
      apiFalsa({ gets: { "/api/admin/productos/9": SAUVAGE } });

      await renderEditor({ id: "9", recienCreado: true });

      expect(screen.getByRole("heading", { name: "Dior Sauvage" })).toBeTruthy();
      expect(screen.getByLabelText("Nombre").value).toBe("Sauvage");
      expect(screen.getByLabelText("Marca").value).toBe("5");
      expect(screen.getByLabelText("Stock").value).toBe("3");
      expect(avisoDeLaPagina().textContent).toBe("Producto creado.");
    });

    it("guardar hace PUT y avisa sin salir de la pantalla", async () => {
      const llamar = apiFalsa({
        gets: { "/api/admin/productos/9": SAUVAGE },
        acciones: { PUT: async (cuerpo) => ({ ...SAUVAGE, ...cuerpo }) },
      });
      await renderEditor({ id: "9" });

      completar("Precio", "195000");
      await act(async () => fireEvent.click(screen.getByRole("button", { name: "Guardar cambios" })));

      expect(llamar).toHaveBeenCalledWith(
        "/api/admin/productos/9",
        expect.objectContaining({ metodo: "PUT", cuerpo: expect.objectContaining({ precio: 195000 }) }),
      );
      expect(avisoDeLaPagina().textContent).toBe("Cambios guardados.");
      expect(router.push).not.toHaveBeenCalled();
    });

    it("un producto que no existe o es de otra perfumería muestra que no se encontró", async () => {
      apiFalsa({ gets: { "/api/admin/productos/77": new ErrorApi({ status: 404, mensaje: "No encontrado" }) } });

      await renderEditor({ id: "77" });

      expect(screen.getByText(/No encontramos este producto/)).toBeTruthy();
      expect(screen.queryByRole("button", { name: "Guardar cambios" })).toBeNull();
    });

    it("eliminar confirmado borra y vuelve al listado", async () => {
      const llamar = apiFalsa({
        gets: { "/api/admin/productos/9": SAUVAGE },
        acciones: { DELETE: async () => null },
      });
      vi.spyOn(window, "confirm").mockReturnValue(true);
      await renderEditor({ id: "9" });

      await act(async () => fireEvent.click(screen.getByRole("button", { name: "Eliminar producto" })));

      expect(window.confirm).toHaveBeenCalledWith(expect.stringContaining("¿Eliminar «Dior Sauvage»?"));
      expect(llamar).toHaveBeenCalledWith("/api/admin/productos/9", { metodo: "DELETE" });
      expect(router.push).toHaveBeenCalledWith("/admin/productos");
    });

    it("eliminar cancelado no llama a la API", async () => {
      const llamar = apiFalsa({ gets: { "/api/admin/productos/9": SAUVAGE } });
      vi.spyOn(window, "confirm").mockReturnValue(false);
      await renderEditor({ id: "9" });

      fireEvent.click(screen.getByRole("button", { name: "Eliminar producto" }));

      expect(llamar).not.toHaveBeenCalledWith(expect.anything(), { metodo: "DELETE" });
    });

    it("si eliminar falla muestra el mensaje y se queda", async () => {
      apiFalsa({
        gets: { "/api/admin/productos/9": SAUVAGE },
        acciones: {
          DELETE: async () => {
            throw new ErrorApi({ status: 0, mensaje: "No se pudo conectar" });
          },
        },
      });
      vi.spyOn(window, "confirm").mockReturnValue(true);
      await renderEditor({ id: "9" });

      await act(async () => fireEvent.click(screen.getByRole("button", { name: "Eliminar producto" })));

      expect(screen.getByRole("alert").textContent).toBe("No se pudo conectar");
      expect(router.push).not.toHaveBeenCalled();
    });
  });
});
