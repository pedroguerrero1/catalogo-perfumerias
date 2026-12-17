import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import TarjetaProducto from "./TarjetaProducto";

const producto = (cambios = {}) => ({
  id: 1,
  nombre: "Sauvage",
  slug: "dior-sauvage-edp-100ml",
  marca: { id: 10, nombre: "Dior" },
  tipoProducto: { id: 20, nombre: "EDP" },
  mililitros: 100,
  precio: 189000,
  disponible: true,
  ...cambios,
});

describe("TarjetaProducto", () => {
  it("muestra marca, nombre, presentación y precio", () => {
    render(<TarjetaProducto producto={producto()} slugPerfumeria="lumiere" />);

    expect(screen.getByRole("heading", { level: 3 }).textContent).toBe("Sauvage");
    expect(screen.getByText("EDP · 100 ml")).toBeTruthy();
    expect(screen.getByText(/189\.000/)).toBeTruthy();
  });

  it("el nombre enlaza al detalle del producto dentro de la perfumería", () => {
    render(<TarjetaProducto producto={producto()} slugPerfumeria="lumiere" />);

    expect(screen.getByRole("link", { name: "Sauvage" }).getAttribute("href")).toBe(
      "/lumiere/productos/dior-sauvage-edp-100ml",
    );
  });

  it("un producto disponible no dice Sin stock", () => {
    render(<TarjetaProducto producto={producto()} slugPerfumeria="lumiere" />);

    expect(screen.queryByText("Sin stock")).toBeNull();
  });

  it("con foto la pide en el tamaño de la grilla, diferida y sin repetir el nombre como texto alternativo", () => {
    const { container } = render(
      <TarjetaProducto
        producto={producto({
          imagenUrl: "https://res.cloudinary.com/nube/image/upload/v1/perfumerias/1/productos/abc.jpg",
        })}
        slugPerfumeria="lumiere"
      />,
    );

    const foto = container.querySelector("img");
    expect(foto.getAttribute("alt")).toBe("");
    expect(foto.getAttribute("loading")).toBe("lazy");
    expect(foto.getAttribute("src")).toBe(
      "https://res.cloudinary.com/nube/image/upload/c_fill,g_auto,ar_1:1,f_auto,q_auto,w_300/v1/perfumerias/1/productos/abc.jpg",
    );
    expect(foto.getAttribute("srcset")).toContain("w_600");
  });

  it("sin foto muestra la marca en el lugar de la imagen", () => {
    const { container } = render(<TarjetaProducto producto={producto({ imagenUrl: null })} slugPerfumeria="lumiere" />);

    expect(container.querySelector("img")).toBeNull();
    expect(screen.getAllByText("Dior")).toHaveLength(2); // el recuadro y la línea de la marca
  });

  it("un producto sin stock lo dice claramente", () => {
    render(<TarjetaProducto producto={producto({ disponible: false })} slugPerfumeria="lumiere" pagosHabilitados />);

    expect(screen.getByText("Sin stock")).toBeTruthy();
    expect(screen.queryByRole("button", { name: "Agregar al carrito" })).toBeNull();
  });

  it("un producto disponible se puede agregar al carrito desde la grilla", () => {
    render(<TarjetaProducto producto={producto()} slugPerfumeria="lumiere" pagosHabilitados />);

    expect(screen.getByRole("button", { name: "Agregar al carrito" })).toBeTruthy();
  });

  it("sin pagos habilitados muestra el producto y el precio, sin botón de compra", () => {
    render(<TarjetaProducto producto={producto()} slugPerfumeria="lumiere" pagosHabilitados={false} />);

    expect(screen.getByText("Sauvage")).toBeTruthy();
    expect(screen.queryByRole("button", { name: "Agregar al carrito" })).toBeNull();
  });
});
