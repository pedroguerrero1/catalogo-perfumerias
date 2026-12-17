import { beforeEach, describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen, within } from "@testing-library/react";
import { ErrorApi } from "@/services/api";
import { useSesion } from "@/context/SesionContext";
import ListaPedidos from "./ListaPedidos";

const router = { push: vi.fn() };
vi.mock("next/navigation", () => ({ useRouter: () => router }));
vi.mock("@/context/SesionContext", () => ({ useSesion: vi.fn() }));

function pedido(datos) {
  return {
    id: 1,
    codigo: "K7MQ4XHT2P",
    estado: "PAGADO",
    compradorNombre: "Ana Pérez",
    tipoEntrega: "RETIRO",
    total: 378000,
    creadoEn: "2026-12-17T17:29:25.600629",
    ...datos,
  };
}

function pagina(contenido, { totalElementos = contenido.length, totalPaginas = 1 } = {}) {
  return { contenido, pagina: 0, tamanio: 20, totalElementos, totalPaginas };
}

function apiFalsa(respuesta) {
  const llamar = vi.fn(async () => respuesta);
  vi.mocked(useSesion).mockReturnValue({ llamarApiConSesion: llamar });
  return llamar;
}

async function renderLista(props = {}) {
  render(<ListaPedidos pagina={1} {...props} />);
  await act(async () => {});
}

describe("ListaPedidos", () => {
  beforeEach(() => {
    router.push.mockReset();
  });

  it("muestra cada pedido con su comprador, fecha, entrega, total y estado, y enlaza al detalle", async () => {
    const llamar = apiFalsa(pagina([pedido(), pedido({ id: 2, codigo: "ZK4JV2G6CG", estado: "PENDIENTE_PAGO", tipoEntrega: "ENVIO" })]));

    await renderLista();

    expect(llamar).toHaveBeenCalledWith("/api/admin/pedidos?pagina=0&tamanio=20");
    expect(screen.getByText("2 pedidos")).toBeTruthy();
    const fila = screen.getByRole("link", { name: "K7MQ4XHT2P" }).closest("tr");
    expect(screen.getByRole("link", { name: "K7MQ4XHT2P" }).getAttribute("href")).toBe("/admin/pedidos/1");
    expect(within(fila).getByText("Ana Pérez")).toBeTruthy();
    expect(within(fila).getByText("17/12/2026 17:29")).toBeTruthy();
    expect(within(fila).getByText("Retiro en el local")).toBeTruthy();
    expect(within(fila).getByText("Pagado")).toBeTruthy();
    expect(within(screen.getByRole("link", { name: "ZK4JV2G6CG" }).closest("tr")).getByText("Pendiente de pago")).toBeTruthy();
  });

  it("con estado en la URL filtra y lo muestra elegido", async () => {
    const llamar = apiFalsa(pagina([pedido()]));

    await renderLista({ pagina: 2, estado: "PAGADO" });

    expect(llamar).toHaveBeenCalledWith("/api/admin/pedidos?pagina=1&tamanio=20&estado=PAGADO");
    expect(screen.getByLabelText("Estado").value).toBe("PAGADO");
  });

  it("cambiar el filtro vuelve a la primera página, y Todos lo quita", async () => {
    apiFalsa(pagina([pedido()]));
    await renderLista({ pagina: 3, estado: "PAGADO" });

    fireEvent.change(screen.getByLabelText("Estado"), { target: { value: "REQUIERE_REVISION" } });
    expect(router.push).toHaveBeenLastCalledWith("/admin/pedidos?estado=REQUIERE_REVISION");

    fireEvent.change(screen.getByLabelText("Estado"), { target: { value: "" } });
    expect(router.push).toHaveBeenLastCalledWith("/admin/pedidos");
  });

  it("sin pedidos lo dice", async () => {
    apiFalsa(pagina([]));
    await renderLista();
    expect(screen.getByText("Todavía no recibiste pedidos.")).toBeTruthy();
  });

  it("sin pedidos en el estado filtrado nombra el estado", async () => {
    apiFalsa(pagina([]));
    await renderLista({ estado: "REQUIERE_REVISION" });
    expect(screen.getByText("No hay pedidos en estado «En revisión».")).toBeTruthy();
  });

  it("si la API falla muestra el error", async () => {
    vi.mocked(useSesion).mockReturnValue({
      llamarApiConSesion: vi.fn(async () => {
        throw new ErrorApi({ status: 500, mensaje: "Error interno del servidor" });
      }),
    });

    await renderLista();

    expect(screen.getByRole("alert").textContent).toBe("Error interno del servidor");
  });
});
