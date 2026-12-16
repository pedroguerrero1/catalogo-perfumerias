import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import FiltrosCatalogo from "./FiltrosCatalogo";

const MARCAS = [
  { id: 10, nombre: "Dior" },
  { id: 11, nombre: "Lancôme" },
];
const CATEGORIAS = [{ id: 30, nombre: "Perfumes", slug: "perfumes" }];

function renderizar(filtros = {}) {
  return render(<FiltrosCatalogo ruta="/lumiere" filtros={filtros} marcas={MARCAS} categorias={CATEGORIAS} />);
}

describe("FiltrosCatalogo", () => {
  it("es un formulario GET a la página de la perfumería: funciona sin JavaScript", () => {
    renderizar();

    const formulario = screen.getByRole("search");
    expect(formulario.getAttribute("method")).toBe("get");
    expect(formulario.getAttribute("action")).toBe("/lumiere");
  });

  it("los campos usan los nombres de los parámetros de la URL", () => {
    const { container } = renderizar();

    const nombres = [...container.querySelectorAll("[name]")].map((campo) => campo.getAttribute("name"));
    expect(nombres).toEqual(["buscar", "categoria", "marca", "genero", "orden", "precioMin", "precioMax"]);
  });

  it("ofrece las marcas y categorías de la perfumería, con su id como valor", () => {
    renderizar();

    const marca = screen.getByLabelText("Marca");
    expect([...marca.options].map((opcion) => [opcion.value, opcion.textContent])).toEqual([
      ["", "Todas"],
      ["10", "Dior"],
      ["11", "Lancôme"],
    ]);
  });

  it("muestra los filtros aplicados y abre el desplegable", () => {
    const { container } = renderizar({ buscar: "sauv", marca: "11", orden: "PRECIO_DESC" });

    expect(screen.getByRole("searchbox").value).toBe("sauv");
    expect(screen.getByLabelText("Marca").value).toBe("11");
    expect(screen.getByLabelText("Ordenar por").value).toBe("PRECIO_DESC");
    expect(container.querySelector("details").open).toBe(true);
  });

  it("solo con búsqueda el desplegable queda cerrado", () => {
    const { container } = renderizar({ buscar: "sauv" });

    expect(container.querySelector("details").open).toBe(false);
  });

  it("Limpiar vuelve al catálogo sin filtros", () => {
    renderizar({ marca: "10" });

    expect(screen.getByRole("link", { name: "Limpiar" }).getAttribute("href")).toBe("/lumiere");
  });

  it("en la página de categoría filtra esa misma página y no ofrece elegir otra categoría", () => {
    render(
      <FiltrosCatalogo
        ruta="/lumiere/categorias/decants"
        filtros={{}}
        marcas={MARCAS}
        categorias={CATEGORIAS}
        mostrarCategoria={false}
      />,
    );

    expect(screen.getByRole("search").getAttribute("action")).toBe("/lumiere/categorias/decants");
    expect(screen.queryByLabelText("Categoría")).toBeNull();
    expect(screen.getByRole("link", { name: "Limpiar" }).getAttribute("href")).toBe("/lumiere/categorias/decants");
  });
});
