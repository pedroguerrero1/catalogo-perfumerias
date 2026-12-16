import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import Inicio from "./page";

describe("Inicio", () => {
  it("muestra el nombre de la plataforma como título principal", () => {
    render(<Inicio />);

    const titulo = screen.getByRole("heading", { level: 1 });

    expect(titulo.textContent).toBe("Catálogo de Perfumerías");
  });
});
