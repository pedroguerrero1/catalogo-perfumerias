import { afterEach, describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen, within } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import { useSesion } from "@/context/SesionContext";
import ListaEditable from "./ListaEditable";

vi.mock("@/context/SesionContext", () => ({ useSesion: vi.fn() }));

const RUTA = "/api/admin/marcas";

// API falsa: cada GET devuelve la siguiente lista de `listas` (la última se repite);
// POST, PUT y DELETE responden con lo que diga `acciones`.
function apiFalsa({ listas, acciones = {} }) {
  let pedidos = 0;
  const llamar = vi.fn(async (ruta, { metodo = "GET" } = {}) => {
    if (metodo === "GET") {
      return listas[Math.min(pedidos++, listas.length - 1)];
    }
    return acciones[metodo]();
  });
  vi.mocked(useSesion).mockReturnValue({ llamarApiConSesion: llamar });
  return llamar;
}

async function renderLista() {
  render(
    <ListaEditable
      titulo="Marcas"
      rutaApi={RUTA}
      etiquetaNueva="Nueva marca"
      largoNombre={80}
      textoVacio="Todavía no cargaste marcas."
    />,
  );
  // Espera a que termine la primera carga.
  await act(async () => {});
}

function filaDe(nombre) {
  return screen.getByText(nombre).closest("li");
}

describe("ListaEditable", () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("muestra los items que devuelve la API", async () => {
    apiFalsa({ listas: [[{ id: 1, nombre: "Chanel" }, { id: 2, nombre: "Dior" }]] });

    await renderLista();

    expect(screen.getByRole("heading", { name: "Marcas" })).toBeTruthy();
    expect(screen.getAllByRole("listitem").map((li) => li.querySelector("span").textContent)).toEqual([
      "Chanel",
      "Dior",
    ]);
  });

  it("sin items muestra el texto de lista vacía", async () => {
    apiFalsa({ listas: [[]] });

    await renderLista();

    expect(screen.getByText("Todavía no cargaste marcas.")).toBeTruthy();
  });

  it("si la carga falla muestra el error", async () => {
    vi.mocked(useSesion).mockReturnValue({
      llamarApiConSesion: vi.fn().mockRejectedValue(new ErrorApi({ status: 0, mensaje: "No se pudo conectar" })),
    });

    await renderLista();

    expect(screen.getByRole("alert").textContent).toBe("No se pudo conectar");
  });

  it("agregar crea el item, avisa y vuelve a pedir la lista", async () => {
    const llamar = apiFalsa({
      listas: [[], [{ id: 3, nombre: "Lancôme" }]],
      acciones: { POST: async () => ({ id: 3, nombre: "Lancôme" }) },
    });
    await renderLista();

    fireEvent.change(screen.getByLabelText("Nueva marca"), { target: { value: "Lancôme" } });
    await act(async () => fireEvent.click(screen.getByRole("button", { name: "Agregar" })));

    expect(llamar).toHaveBeenCalledWith(RUTA, { metodo: "POST", cuerpo: { nombre: "Lancôme" } });
    expect(screen.getByRole("status").textContent).toBe("Se agregó «Lancôme».");
    expect(filaDe("Lancôme")).toBeTruthy();
  });

  it("editar muestra el nombre en un campo y guarda el cambio", async () => {
    const llamar = apiFalsa({
      listas: [[{ id: 1, nombre: "Dior" }], [{ id: 1, nombre: "Christian Dior" }]],
      acciones: { PUT: async () => ({ id: 1, nombre: "Christian Dior" }) },
    });
    await renderLista();

    fireEvent.click(screen.getByRole("button", { name: "Editar Dior" }));
    const campo = screen.getByLabelText("Nombre");
    expect(campo.value).toBe("Dior");
    fireEvent.change(campo, { target: { value: "Christian Dior" } });
    await act(async () => fireEvent.click(screen.getByRole("button", { name: "Guardar" })));

    expect(llamar).toHaveBeenCalledWith(`${RUTA}/1`, { metodo: "PUT", cuerpo: { nombre: "Christian Dior" } });
    expect(screen.queryByLabelText("Nombre")).toBeNull();
    expect(screen.getByRole("status").textContent).toBe("Se guardó «Christian Dior».");
  });

  it("eliminar pide confirmación y, si se cancela, no llama a la API", async () => {
    const llamar = apiFalsa({ listas: [[{ id: 1, nombre: "Dior" }]] });
    vi.spyOn(window, "confirm").mockReturnValue(false);
    await renderLista();

    fireEvent.click(screen.getByRole("button", { name: "Eliminar Dior" }));

    expect(window.confirm).toHaveBeenCalledWith("¿Eliminar «Dior»? No se puede deshacer.");
    expect(llamar).not.toHaveBeenCalledWith(expect.anything(), { metodo: "DELETE" });
  });

  it("eliminar confirmado borra el item y avisa", async () => {
    const llamar = apiFalsa({
      listas: [[{ id: 1, nombre: "Dior" }], []],
      acciones: { DELETE: async () => null },
    });
    vi.spyOn(window, "confirm").mockReturnValue(true);
    await renderLista();

    await act(async () => fireEvent.click(screen.getByRole("button", { name: "Eliminar Dior" })));

    expect(llamar).toHaveBeenCalledWith(`${RUTA}/1`, { metodo: "DELETE" });
    expect(screen.getByRole("status").textContent).toBe("Se eliminó «Dior».");
    expect(screen.getByText("Todavía no cargaste marcas.")).toBeTruthy();
  });

  it("si el backend no deja eliminar, muestra su mensaje y el item sigue", async () => {
    apiFalsa({
      listas: [[{ id: 1, nombre: "Dior" }]],
      acciones: {
        DELETE: async () => {
          throw new ErrorApi({ status: 409, mensaje: "No se puede eliminar la marca porque tiene productos asignados" });
        },
      },
    });
    vi.spyOn(window, "confirm").mockReturnValue(true);
    await renderLista();

    await act(async () => fireEvent.click(screen.getByRole("button", { name: "Eliminar Dior" })));

    expect(screen.getByRole("alert").textContent).toBe(
      "No se puede eliminar la marca porque tiene productos asignados",
    );
    expect(within(filaDe("Dior")).getByRole("button", { name: "Eliminar Dior" }).disabled).toBe(false);
  });

  it("con descripción la muestra en la lista y la manda al editar", async () => {
    const categoria = { id: 4, nombre: "Perfumes", slug: "perfumes", descripcion: "Fragancias de diseñador" };
    const llamar = apiFalsa({
      listas: [[categoria]],
      acciones: { PUT: async () => ({ ...categoria, descripcion: "Originales" }) },
    });
    render(
      <ListaEditable
        titulo="Categorías"
        rutaApi="/api/admin/categorias"
        etiquetaNueva="Nueva categoría"
        largoNombre={80}
        conDescripcion
        largoDescripcion={500}
        textoVacio="Sin categorías"
      />,
    );
    await act(async () => {});

    expect(within(filaDe("Perfumes")).getByText("Fragancias de diseñador")).toBeTruthy();

    fireEvent.click(screen.getByRole("button", { name: "Editar Perfumes" }));
    const fila = screen.getByRole("button", { name: "Guardar" }).closest("li");
    fireEvent.change(within(fila).getByLabelText("Descripción"), { target: { value: "Originales" } });
    await act(async () => fireEvent.click(screen.getByRole("button", { name: "Guardar" })));

    expect(llamar).toHaveBeenCalledWith("/api/admin/categorias/4", {
      metodo: "PUT",
      cuerpo: { nombre: "Perfumes", descripcion: "Originales" },
    });
  });
});
