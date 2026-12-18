import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import { crearPedido } from "@/services/pedidoPublicoService";
import FormularioPedido from "./FormularioPedido";

vi.mock("@/services/pedidoPublicoService", () => ({ crearPedido: vi.fn() }));

const ITEMS = [{ productoId: 9, cantidad: 2, nombre: "Sauvage", precio: 189000 }];

function renderFormulario(onCreado = vi.fn()) {
  render(<FormularioPedido slugPerfumeria="lumiere" items={ITEMS} onCreado={onCreado} />);
  return onCreado;
}

function completar(etiqueta, valor) {
  fireEvent.change(screen.getByLabelText(etiqueta), { target: { value: valor } });
}

function fallaConError(datosError) {
  vi.mocked(crearPedido).mockImplementation(async () => {
    throw new ErrorApi(datosError);
  });
}

function confirmar() {
  fireEvent.click(screen.getByRole("button", { name: "Continuar al pago" }));
}

describe("FormularioPedido", () => {
  // Con llaves: mockReset() devuelve el mock, y una función devuelta por beforeEach Vitest la corre como limpieza
  // al terminar el test (llamaría a crearPedido y tiraría el error configurado).
  beforeEach(() => {
    vi.mocked(crearPedido).mockReset();
  });

  it("crea el pedido con los datos del comprador y avisa con el pedido creado", async () => {
    const pedido = { codigo: "K7MQ4XHT2P", estado: "PENDIENTE_PAGO" };
    vi.mocked(crearPedido).mockResolvedValue(pedido);
    const onCreado = renderFormulario();

    completar("Nombre y apellido", "Ana Pérez");
    completar("Email", "ana@test.com");
    completar("Teléfono (WhatsApp)", "1122334455");
    fireEvent.click(screen.getByLabelText("Retiro en el local"));
    confirmar();

    await waitFor(() => expect(onCreado).toHaveBeenCalledWith(pedido));
    expect(crearPedido).toHaveBeenCalledWith(
      "lumiere",
      {
        compradorNombre: "Ana Pérez",
        compradorEmail: "ana@test.com",
        compradorTelefono: "1122334455",
        tipoEntrega: "RETIRO",
        direccionEntrega: "",
      },
      ITEMS,
    );
  });

  it("la dirección aparece solo al elegir envío", () => {
    renderFormulario();
    expect(screen.queryByLabelText("Dirección de entrega")).toBeNull();

    fireEvent.click(screen.getByLabelText("Envío a domicilio"));

    expect(screen.getByLabelText("Dirección de entrega")).toBeTruthy();
  });

  it("muestra cada error del backend en su campo y sin elegir entrega manda null", async () => {
    fallaConError({
      status: 400,
      mensaje: "La petición tiene campos inválidos",
      errores: { compradorEmail: "El email no es válido", tipoEntrega: "Elegí retiro o envío" },
    });
    const onCreado = renderFormulario();

    confirmar();

    expect(await screen.findByText("El email no es válido")).toBeTruthy();
    expect(screen.getByText("Elegí retiro o envío")).toBeTruthy();
    expect(screen.getByLabelText("Email").getAttribute("aria-invalid")).toBe("true");
    expect(vi.mocked(crearPedido).mock.calls[0][1].tipoEntrega).toBeNull();
    expect(onCreado).not.toHaveBeenCalled();
    // Se puede corregir y volver a enviar.
    expect(screen.getByRole("button", { name: "Continuar al pago" }).disabled).toBe(false);
  });

  it("sin stock muestra el mensaje del backend", async () => {
    fallaConError({ status: 409, mensaje: "No hay stock suficiente de Sauvage 100 ml" });
    renderFormulario();

    confirmar();

    expect((await screen.findByRole("alert")).textContent).toBe("No hay stock suficiente de Sauvage 100 ml");
  });

  it("un producto que ya no está a la venta se explica en palabras del comprador", async () => {
    fallaConError({ status: 404, mensaje: "Producto con id 9 no encontrado" });
    renderFormulario();

    confirmar();

    expect((await screen.findByRole("alert")).textContent).toBe(
      "Un producto del carrito ya no está a la venta. Quitalo y volvé a intentar.",
    );
  });
});
