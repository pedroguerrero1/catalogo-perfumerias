import { describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import FormularioRecurso from "./FormularioRecurso";

function escribir(etiqueta, texto) {
  fireEvent.change(screen.getByLabelText(etiqueta), { target: { value: texto } });
}

async function enviar(texto = "Agregar") {
  await act(async () => fireEvent.click(screen.getByRole("button", { name: texto })));
}

describe("FormularioRecurso", () => {
  it("sin descripción guarda solo el nombre y, si se pidió, limpia el campo", async () => {
    const alGuardar = vi.fn().mockResolvedValue();
    render(<FormularioRecurso etiqueta="Nueva marca" textoBoton="Agregar" alGuardar={alGuardar} limpiarAlGuardar />);

    escribir("Nueva marca", "Dior");
    await enviar();

    expect(alGuardar).toHaveBeenCalledWith({ nombre: "Dior" });
    expect(screen.getByLabelText("Nueva marca").value).toBe("");
    expect(screen.queryByLabelText("Descripción")).toBeNull();
  });

  it("con descripción guarda nombre y descripción", async () => {
    const alGuardar = vi.fn().mockResolvedValue();
    render(<FormularioRecurso etiqueta="Nueva categoría" conDescripcion textoBoton="Agregar" alGuardar={alGuardar} />);

    escribir("Nueva categoría", "Perfumes");
    escribir("Descripción", "Fragancias de diseñador");
    await enviar();

    expect(alGuardar).toHaveBeenCalledWith({ nombre: "Perfumes", descripcion: "Fragancias de diseñador" });
  });

  it("mientras guarda deshabilita el botón", async () => {
    let terminar;
    const alGuardar = vi.fn(() => new Promise((resolve) => (terminar = resolve)));
    render(<FormularioRecurso etiqueta="Nueva marca" textoBoton="Agregar" alGuardar={alGuardar} />);

    fireEvent.click(screen.getByRole("button", { name: "Agregar" }));

    expect(screen.getByRole("button", { name: "Guardando…" }).disabled).toBe(true);
    await act(async () => terminar());
    expect(screen.getByRole("button", { name: "Agregar" }).disabled).toBe(false);
  });

  it("cada error de validación va debajo de su campo y se conserva lo escrito", async () => {
    const error = new ErrorApi({
      status: 400,
      mensaje: "Hay datos inválidos",
      errores: { nombre: "El nombre es obligatorio", descripcion: "La descripción no puede superar los 500 caracteres" },
    });
    render(
      <FormularioRecurso
        etiqueta="Nueva categoría"
        conDescripcion
        textoBoton="Agregar"
        alGuardar={vi.fn().mockRejectedValue(error)}
        limpiarAlGuardar
      />,
    );

    escribir("Nueva categoría", "   ");
    await enviar();

    const nombre = screen.getByLabelText("Nueva categoría");
    expect(nombre.getAttribute("aria-invalid")).toBe("true");
    expect(nombre.getAttribute("aria-describedby")).toBe(screen.getByText("El nombre es obligatorio").id);
    expect(screen.getByLabelText("Descripción").getAttribute("aria-invalid")).toBe("true");
    expect(nombre.value).toBe("   ");
    expect(screen.queryByRole("alert")).toBeNull();
  });

  it("un error que no es de un campo (ej.: nombre repetido) va en un aviso", async () => {
    const error = new ErrorApi({ status: 409, mensaje: "Ya existe una marca con el nombre Dior" });
    render(<FormularioRecurso etiqueta="Nueva marca" textoBoton="Agregar" alGuardar={vi.fn().mockRejectedValue(error)} />);

    escribir("Nueva marca", "Dior");
    await enviar();

    expect(screen.getByRole("alert").textContent).toBe("Ya existe una marca con el nombre Dior");
  });

  it("al editar empieza con los valores actuales y permite cancelar", () => {
    const alCancelar = vi.fn();
    render(
      <FormularioRecurso
        etiqueta="Nombre"
        valoresIniciales={{ nombre: "Perfumes", descripcion: null }}
        conDescripcion
        textoBoton="Guardar"
        alGuardar={vi.fn()}
        alCancelar={alCancelar}
      />,
    );

    fireEvent.click(screen.getByRole("button", { name: "Cancelar" }));

    expect(screen.getByLabelText("Nombre").value).toBe("Perfumes");
    // Una descripción null de la API se muestra como campo vacío.
    expect(screen.getByLabelText("Descripción").value).toBe("");
    expect(alCancelar).toHaveBeenCalled();
  });
});
