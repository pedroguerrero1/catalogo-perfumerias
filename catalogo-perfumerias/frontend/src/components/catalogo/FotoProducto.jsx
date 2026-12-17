import { fotoCuadrada } from "@/utils/imagenes";
import estilos from "./FotoProducto.module.css";

// Foto cuadrada de un producto, o el recuadro con la marca si todavía no tiene (mismo lugar y proporción:
// la grilla no salta). Va dentro de un contenedor con aspect-ratio 1 / 1, que pone el borde y el fondo.
//
// - anchos y sizes: el navegador baja la versión justa para el tamaño en pantalla (D-037).
// - prioritaria: la foto principal del detalle es lo más grande de la página (LCP), así que se pide enseguida;
//   en la grilla se pide recién cuando se acerca a la pantalla.
// - alt: "" cuando el nombre del producto ya está escrito al lado (tarjeta), para que el lector de pantalla
//   no lo lea dos veces.
export default function FotoProducto({ producto, alt, anchos, sizes, prioritaria = false }) {
  if (!producto.imagenUrl) {
    return (
      <span className={estilos.sinFoto} aria-hidden="true">
        {producto.marca.nombre}
      </span>
    );
  }
  const { src, srcSet } = fotoCuadrada(producto.imagenUrl, anchos);
  return (
    // <img> y no next/image: Cloudinary ya achica y optimiza, y next/image lo haría de nuevo en el servidor (D-037).
    // eslint-disable-next-line @next/next/no-img-element
    <img
      className={estilos.foto}
      src={src}
      srcSet={srcSet}
      sizes={sizes}
      alt={alt}
      width={anchos[anchos.length - 1]}
      height={anchos[anchos.length - 1]}
      loading={prioritaria ? "eager" : "lazy"}
      fetchPriority={prioritaria ? "high" : "auto"}
      decoding="async"
    />
  );
}
