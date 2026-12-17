import { describe, expect, it } from "vitest";
import { fotoCuadrada, imagenOpenGraph, logoParaEncabezado, transformar } from "./imagenes";

const ORIGINAL = "https://res.cloudinary.com/nube/image/upload/v1700000000/perfumerias/1/productos/abc.jpg";
const con = (transformacion) =>
  `https://res.cloudinary.com/nube/image/upload/${transformacion}/v1700000000/perfumerias/1/productos/abc.jpg`;

describe("transformar", () => {
  it("inserta la transformación después de /image/upload/", () => {
    expect(transformar(ORIGINAL, "w_600")).toBe(con("w_600"));
  });

  it("una URL que no es de Cloudinary vuelve igual", () => {
    expect(transformar("https://otro.test/image/upload/foto.jpg", "w_600")).toBe(
      "https://otro.test/image/upload/foto.jpg",
    );
    expect(transformar("https://res.cloudinary.com/nube/video/upload/a.mp4", "w_600")).toBe(
      "https://res.cloudinary.com/nube/video/upload/a.mp4",
    );
  });

  it("sin URL o con una inválida no rompe", () => {
    expect(transformar(null, "w_600")).toBeNull();
    expect(transformar("", "w_600")).toBe("");
    expect(transformar("no es una url", "w_600")).toBe("no es una url");
  });
});

describe("fotoCuadrada", () => {
  it("arma src con el ancho más chico y un srcSet con cada ancho, recortado al cuadrado", () => {
    const { src, srcSet } = fotoCuadrada(ORIGINAL, [300, 600]);

    expect(src).toBe(con("c_fill,g_auto,ar_1:1,f_auto,q_auto,w_300"));
    expect(srcSet).toBe(
      `${con("c_fill,g_auto,ar_1:1,f_auto,q_auto,w_300")} 300w, ${con("c_fill,g_auto,ar_1:1,f_auto,q_auto,w_600")} 600w`,
    );
  });
});

describe("logoParaEncabezado", () => {
  it("no recorta y pide el doble de alto para pantallas de alta densidad", () => {
    expect(logoParaEncabezado(ORIGINAL, 40)).toBe(con("c_fit,h_80,f_auto,q_auto"));
  });
});

describe("imagenOpenGraph", () => {
  it("pide 1200 × 630 en JPG, sin recortar", () => {
    expect(imagenOpenGraph(ORIGINAL)).toBe(con("c_pad,b_white,w_1200,h_630,f_jpg,q_auto"));
  });
});
