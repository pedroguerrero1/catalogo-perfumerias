import { describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import CampoRapido from "./CampoRapido";

const ETIQUETA = "Stock de Dior Sauvage";

function renderCampo(alGuardar = vi.fn(), props = {}) {
  render(<CampoRapido etiqueta={ETIQUETA} campo="stock" valorInicial={5} alGuardar={alGuardar} {...props} />);
  return screen.getByLabelText(ETIQUETA);
}

function botonGuardar() {
  return screen.queryByRole("button", { name: `Guardar ${ETIQUETA}` });
}

describe("CampoRapido", () => {
  it("muestra Guardar solo cuando el valor cambió", () => {
    const input = renderCampo();
    expect(input.value).toBe("5");
    expect(botonGuardar()).toBeNull();

    fireEvent.change(input, { target: { value: "8" } });

    expect(botonGuardar()).toBeTruthy();
  });

  it("guarda el número, muestra el valor que devolvió el backend y avisa", async () => {
    const alGuardar = vi.fn().mockResolvedValue({ id: 1, stock: 8 });
    const input = renderCampo(alGuardar);

    fireEvent.change(input, { target: { value: "8" } });
    await act(async () => fireEvent.submit(input.closest("form")));

    expect(alGuardar).toHaveBeenCalledWith(8);
    expect(screen.getByRole("status").textContent).toBe("Guardado");
  });

  it("vacío se manda como null para que el backend responda su mensaje, y se muestra debajo", async () => {
    const error = new ErrorApi({ status: 400, mensaje: "Hay datos inválidos", errores: { stock: "El stock es obligatorio" } });
    const alGuardar = vi.fn().mockRejectedValue(error);
    const input = renderCampo(alGuardar);

    fireEvent.change(input, { target: { value: "" } });
    await act(async () => fireEvent.click(botonGuardar()));

    expect(alGuardar).toHaveBeenCalledWith(null);
    expect(input.getAttribute("aria-invalid")).toBe("true");
    expect(input.getAttribute("aria-describedby")).toBe(screen.getByText("El stock es obligatorio").id);
  });

  it("un error que no es del campo muestra el mensaje general", async () => {
    const alGuardar = vi.fn().mockRejectedValue(new ErrorApi({ status: 404, mensaje: "No se encontró el producto" }));
    const input = renderCampo(alGuardar);

    fireEvent.change(input, { target: { value: "3" } });
    await act(async () => fireEvent.click(botonGuardar()));

    expect(screen.getByText("No se encontró el producto")).toBeTruthy();
  });

  it("Escape vuelve al valor guardado", () => {
    const input = renderCampo();

    fireEvent.change(input, { target: { value: "99" } });
    fireEvent.keyDown(input, { key: "Escape" });

    expect(input.value).toBe("5");
    expect(botonGuardar()).toBeNull();
  });
});
