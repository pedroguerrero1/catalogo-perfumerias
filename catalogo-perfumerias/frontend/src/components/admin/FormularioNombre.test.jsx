import { describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import FormularioNombre from "./FormularioNombre";

function escribir(texto) {
  fireEvent.change(screen.getByLabelText("Nueva marca"), { target: { value: texto } });
}

function enviar() {
  fireEvent.click(screen.getByRole("button", { name: "Agregar" }));
}

describe("FormularioNombre", () => {
  it("guarda el nombre escrito y, si se pidió, limpia el campo", async () => {
    const alGuardar = vi.fn().mockResolvedValue();
    render(<FormularioNombre etiqueta="Nueva marca" textoBoton="Agregar" alGuardar={alGuardar} limpiarAlGuardar />);

    escribir("Dior");
    await act(async () => enviar());

    expect(alGuardar).toHaveBeenCalledWith("Dior");
    expect(screen.getByLabelText("Nueva marca").value).toBe("");
  });

  it("mientras guarda deshabilita el botón", async () => {
    let terminar;
    const alGuardar = vi.fn(() => new Promise((resolve) => (terminar = resolve)));
    render(<FormularioNombre etiqueta="Nueva marca" textoBoton="Agregar" alGuardar={alGuardar} />);

    enviar();

    expect(screen.getByRole("button", { name: "Guardando…" }).disabled).toBe(true);
    await act(async () => terminar());
    expect(screen.getByRole("button", { name: "Agregar" }).disabled).toBe(false);
  });

  it("muestra el error de validación del campo y conserva lo escrito", async () => {
    const error = new ErrorApi({
      status: 400,
      mensaje: "Hay datos inválidos",
      errores: { nombre: "El nombre es obligatorio" },
    });
    render(<FormularioNombre etiqueta="Nueva marca" textoBoton="Agregar" alGuardar={vi.fn().mockRejectedValue(error)} limpiarAlGuardar />);

    escribir("   ");
    await act(async () => enviar());

    const input = screen.getByLabelText("Nueva marca");
    expect(input.getAttribute("aria-invalid")).toBe("true");
    expect(screen.getByText("El nombre es obligatorio")).toBeTruthy();
    expect(input.value).toBe("   ");
  });

  it("muestra el mensaje del backend cuando no es de un campo (ej.: nombre repetido)", async () => {
    const error = new ErrorApi({ status: 409, mensaje: "Ya existe una marca con el nombre Dior" });
    render(<FormularioNombre etiqueta="Nueva marca" textoBoton="Agregar" alGuardar={vi.fn().mockRejectedValue(error)} />);

    escribir("Dior");
    await act(async () => enviar());

    expect(screen.getByText("Ya existe una marca con el nombre Dior")).toBeTruthy();
  });

  it("al editar empieza con el valor actual y permite cancelar", () => {
    const alCancelar = vi.fn();
    render(<FormularioNombre etiqueta="Nombre" valorInicial="Dior" textoBoton="Guardar" alGuardar={vi.fn()} alCancelar={alCancelar} />);

    fireEvent.click(screen.getByRole("button", { name: "Cancelar" }));

    expect(screen.getByLabelText("Nombre").value).toBe("Dior");
    expect(alCancelar).toHaveBeenCalled();
  });
});
