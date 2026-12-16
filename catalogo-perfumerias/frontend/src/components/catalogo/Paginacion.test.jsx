import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import Paginacion from "./Paginacion";

describe("Paginacion", () => {
  it("con una sola página no muestra nada", () => {
    const { container } = render(<Paginacion pagina={1} totalPaginas={1} ruta="/lumiere" />);

    expect(container.innerHTML).toBe("");
  });

  it("en la primera página solo ofrece Siguiente", () => {
    render(<Paginacion pagina={1} totalPaginas={3} ruta="/lumiere" />);

    expect(screen.queryByRole("link", { name: "Anterior" })).toBeNull();
    expect(screen.getByRole("link", { name: "Siguiente" }).getAttribute("href")).toBe("/lumiere?pagina=2");
    expect(screen.getByText("Página 1 de 3")).toBeTruthy();
  });

  it("en una página del medio enlaza a la anterior y a la siguiente, conservando los demás parámetros", () => {
    render(<Paginacion pagina={2} totalPaginas={3} ruta="/lumiere" parametros={{ buscar: "dior", pagina: "2" }} />);

    expect(screen.getByRole("link", { name: "Anterior" }).getAttribute("href")).toBe("/lumiere?buscar=dior");
    expect(screen.getByRole("link", { name: "Siguiente" }).getAttribute("href")).toBe(
      "/lumiere?buscar=dior&pagina=3",
    );
  });

  it("en la última página solo ofrece Anterior", () => {
    render(<Paginacion pagina={3} totalPaginas={3} ruta="/lumiere" />);

    expect(screen.queryByRole("link", { name: "Siguiente" })).toBeNull();
  });
});
