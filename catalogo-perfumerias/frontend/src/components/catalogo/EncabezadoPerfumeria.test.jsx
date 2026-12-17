import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import EncabezadoPerfumeria from "./EncabezadoPerfumeria";

const LUMIERE = { slug: "lumiere", nombre: "Perfumería Lumière", logoUrl: null };

describe("EncabezadoPerfumeria", () => {
  it("sin logo muestra el nombre como enlace al inicio", () => {
    const { container } = render(<EncabezadoPerfumeria perfumeria={LUMIERE} />);

    expect(screen.getByRole("link", { name: "Perfumería Lumière" }).getAttribute("href")).toBe("/lumiere");
    expect(container.querySelector("img")).toBeNull();
  });

  it("con logo lo muestra junto al nombre, sin repetir el nombre como texto alternativo", () => {
    const { container } = render(
      <EncabezadoPerfumeria
        perfumeria={{ ...LUMIERE, logoUrl: "https://res.cloudinary.com/nube/image/upload/v1/perfumerias/1/logo/abc.png" }}
      />,
    );

    const logo = container.querySelector("img");
    expect(logo.getAttribute("alt")).toBe("");
    expect(logo.getAttribute("src")).toBe(
      "https://res.cloudinary.com/nube/image/upload/c_fit,h_80,f_auto,q_auto/v1/perfumerias/1/logo/abc.png",
    );
    // El enlace se sigue llamando como la perfumería.
    expect(screen.getByRole("link", { name: "Perfumería Lumière" })).toBeTruthy();
  });

  it("muestra las categorías con enlace a su página", () => {
    render(<EncabezadoPerfumeria perfumeria={LUMIERE} categorias={[{ id: 1, nombre: "Decants", slug: "decants" }]} />);

    expect(screen.getByRole("link", { name: "Decants" }).getAttribute("href")).toBe("/lumiere/categorias/decants");
  });
});
