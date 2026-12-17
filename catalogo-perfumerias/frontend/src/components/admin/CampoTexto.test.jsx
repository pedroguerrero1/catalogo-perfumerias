import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import CampoTexto from "./CampoTexto";

describe("CampoTexto", () => {
  it("asocia la etiqueta al input y le pasa las props", () => {
    render(<CampoTexto etiqueta="Nombre" maxLength={80} defaultValue="Dior" />);

    const input = screen.getByLabelText("Nombre");
    expect(input.getAttribute("maxlength")).toBe("80");
    expect(input.value).toBe("Dior");
    expect(input.getAttribute("aria-invalid")).toBeNull();
  });

  it("con error marca el input como inválido y lo describe con el mensaje", () => {
    render(<CampoTexto etiqueta="Nombre" error="El nombre es obligatorio" />);

    const input = screen.getByLabelText("Nombre");
    expect(input.getAttribute("aria-invalid")).toBe("true");
    expect(input.getAttribute("aria-describedby")).toBe(screen.getByText("El nombre es obligatorio").id);
  });

  it("multilinea usa un textarea y la ayuda también describe el campo", () => {
    render(<CampoTexto etiqueta="Descripción" multilinea ayuda="Se muestra en la página pública." error="Muy larga" />);

    const campo = screen.getByLabelText("Descripción");
    expect(campo.tagName).toBe("TEXTAREA");
    const ids = [screen.getByText("Se muestra en la página pública.").id, screen.getByText("Muy larga").id];
    expect(campo.getAttribute("aria-describedby")).toBe(ids.join(" "));
  });
});
