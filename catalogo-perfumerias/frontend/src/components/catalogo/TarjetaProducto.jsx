import Link from "next/link";
import { formatearPrecio } from "@/utils/formato";
import estilos from "./TarjetaProducto.module.css";

// Un producto en la grilla del catálogo. Toda la tarjeta se puede tocar, pero el enlace es solo el nombre
// (el CSS lo estira sobre la tarjeta): un lector de pantalla anuncia "Sauvage, enlace" y no todo el texto junto.
// La foto llega con el servicio de imágenes (Etapa 11). Mientras tanto, un recuadro con la marca ocupa
// el mismo lugar y la misma proporción, así la grilla no cambia cuando haya fotos.
export default function TarjetaProducto({ producto, slugPerfumeria }) {
  return (
    <article className={estilos.tarjeta}>
      <div className={estilos.imagen} aria-hidden="true">
        <span>{producto.marca.nombre}</span>
      </div>
      <div className={estilos.datos}>
        <p className={estilos.marca}>{producto.marca.nombre}</p>
        <h3 className={estilos.nombre}>
          <Link href={`/${slugPerfumeria}/productos/${producto.slug}`} className={estilos.enlace}>
            {producto.nombre}
          </Link>
        </h3>
        <p className={estilos.presentacion}>
          {producto.tipoProducto.nombre} · {producto.mililitros} ml
        </p>
        <p className={estilos.precio}>{formatearPrecio(producto.precio)}</p>
        {/* Sin stock se ve claro y nunca como disponible (spec.md, Stock). */}
        {!producto.disponible && <p className={estilos.sinStock}>Sin stock</p>}
      </div>
    </article>
  );
}
