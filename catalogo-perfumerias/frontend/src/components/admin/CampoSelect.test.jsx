import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import CampoSelect from "./CampoSelect";

const OPCIONES = [
  { valor: "5", texto: "Dior" },
  { valor: "6", texto: "Chanel" },
];

describe("CampoSelect", () => {
  it("muestra una opción vacía y después las opciones", () => {
    render(<CampoSelect etiqueta="Marca" opciones={OPCIONES} textoVacio="Elegí la marca" defaultValue="" />);

    const opciones = screen.getAllByRole("option").map((opcion) => opcion.textContent);
    expect(opciones).toEqual(["Elegí la marca", "Dior", "Chanel"]);
    expect(screen.getByLabelText("Marca").value).toBe("");
  });

  it("con error marca el select como inválido y lo describe con el mensaje", () => {
    render(<CampoSelect etiqueta="Marca" opciones={OPCIONES} error="La marca es obligatoria" defaultValue="" />);

    const select = screen.getByLabelText("Marca");
    expect(select.getAttribute("aria-invalid")).toBe("true");
    expect(select.getAttribute("aria-describedby")).toBe(screen.getByText("La marca es obligatoria").id);
  });
});
