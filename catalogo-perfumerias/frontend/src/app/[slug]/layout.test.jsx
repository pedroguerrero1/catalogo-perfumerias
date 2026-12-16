import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import { notFound } from "next/navigation";
import { listarCategorias } from "@/services/catalogoPublicoService";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import PerfumeriaLayout, { generateMetadata } from "./layout";

vi.mock("@/services/perfumeriaPublicaService", () => ({ obtenerPerfumeriaPublica: vi.fn() }));
vi.mock("@/services/catalogoPublicoService", () => ({ listarCategorias: vi.fn() }));

// El notFound() real corta la ejecución lanzando un error especial que Next atrapa.
// Acá lanza uno reconocible para verificar que se llamó y que no se siguió adelante.
vi.mock("next/navigation", () => ({
  notFound: vi.fn(() => {
    throw new Error("NEXT_NOT_FOUND");
  }),
}));

const LUMIERE = {
  slug: "lumiere",
  nombre: "Perfumería Lumière",
  colorPrincipal: "#7A3E9D",
  seoTitulo: "Perfumería Lumière | Perfumes importados",
  seoDescripcion: "Perfumes importados y decants de diseñador.",
};

// En Next 16 params llega como promesa.
const paramsDe = (slug) => Promise.resolve({ slug });

describe("layout de la perfumería", () => {
  beforeEach(() => {
    vi.mocked(obtenerPerfumeriaPublica).mockReset();
    vi.mocked(notFound).mockClear();
    vi.mocked(listarCategorias).mockReset();
    vi.mocked(listarCategorias).mockResolvedValue([]);
    vi.stubEnv("SITIO_URL", "https://catalogo.test");
  });

  afterEach(() => {
    vi.unstubAllEnvs();
  });

  describe("generateMetadata", () => {
    it("usa el título y la descripción SEO de la perfumería, con el nombre al final de las páginas internas, y el dominio del sitio", async () => {
      vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(LUMIERE);

      const metadata = await generateMetadata({ params: paramsDe("lumiere") });

      expect(obtenerPerfumeriaPublica).toHaveBeenCalledWith("lumiere");
      expect(metadata).toEqual({
        metadataBase: new URL("https://catalogo.test"),
        title: {
          default: "Perfumería Lumière | Perfumes importados",
          template: "%s | Perfumería Lumière",
        },
        description: "Perfumes importados y decants de diseñador.",
      });
    });

    it("si la perfumería no existe no agrega metadatos: quedan los de la página 404", async () => {
      vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(null);

      expect(await generateMetadata({ params: paramsDe("no-existe") })).toEqual({});
    });
  });

  describe("PerfumeriaLayout", () => {
    // Los Server Components async se pueden llamar como funciones: devuelven el JSX ya resuelto.
    it("muestra el nombre con un enlace al inicio de la perfumería y el contenido de la página", async () => {
      vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(LUMIERE);

      render(await PerfumeriaLayout({ params: paramsDe("lumiere"), children: <p>Contenido</p> }));

      expect(screen.getByRole("link", { name: "Perfumería Lumière" }).getAttribute("href")).toBe("/lumiere");
      expect(screen.getByText("Contenido")).toBeTruthy();
    });

    it("aplica el color de la perfumería y el color de texto que contrasta", async () => {
      vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(LUMIERE);

      const { container } = render(await PerfumeriaLayout({ params: paramsDe("lumiere"), children: <p>Contenido</p> }));

      const contenedor = container.firstElementChild;
      expect(contenedor.style.getPropertyValue("--color-principal")).toBe("#7A3E9D");
      expect(contenedor.style.getPropertyValue("--color-principal-texto")).toBe("#ffffff");
    });

    it("muestra el menú con un enlace a la página de cada categoría", async () => {
      vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(LUMIERE);
      vi.mocked(listarCategorias).mockResolvedValue([
        { id: 31, nombre: "Decants", slug: "decants" },
        { id: 30, nombre: "Perfumes", slug: "perfumes" },
      ]);

      render(await PerfumeriaLayout({ params: paramsDe("lumiere"), children: <p>Contenido</p> }));

      const menu = screen.getByRole("navigation", { name: "Categorías" });
      const enlaces = [...menu.querySelectorAll("a")].map((enlace) => [enlace.textContent, enlace.getAttribute("href")]);
      expect(enlaces).toEqual([
        ["Decants", "/lumiere/categorias/decants"],
        ["Perfumes", "/lumiere/categorias/perfumes"],
      ]);
    });

    it("sin categorías no muestra el menú", async () => {
      vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(LUMIERE);

      render(await PerfumeriaLayout({ params: paramsDe("lumiere"), children: <p>Contenido</p> }));

      expect(screen.queryByRole("navigation", { name: "Categorías" })).toBeNull();
    });

    it("si la perfumería no existe responde 404 sin renderizar nada", async () => {
      vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(null);

      await expect(
        PerfumeriaLayout({ params: paramsDe("no-existe"), children: <p>Contenido</p> }),
      ).rejects.toThrow("NEXT_NOT_FOUND");
      expect(notFound).toHaveBeenCalled();
      expect(listarCategorias).not.toHaveBeenCalled();
    });
  });
});
