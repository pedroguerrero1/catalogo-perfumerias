import Link from "next/link";
import { formatearPrecio } from "@/utils/formato";
import BotonesCompra from "./BotonesCompra";
import FotoProducto from "./FotoProducto";
import estilos from "./TarjetaProducto.module.css";

// Un producto en la grilla del catálogo. Toda la tarjeta se puede tocar, pero el enlace es solo el nombre
// (el CSS lo estira sobre la tarjeta): un lector de pantalla anuncia "Sauvage, enlace" y no todo el texto junto.
// La foto es cuadrada aunque la original no lo sea (D-003). sizes sigue a la grilla: 2 columnas en celulares,
// 3 desde 48rem y 4 desde 64rem, con un tope de 72rem de ancho (cada tarjeta mide como mucho 18rem).
const SIZES = "(min-width: 64rem) 18rem, (min-width: 48rem) 33vw, 50vw";
export default function TarjetaProducto({ producto, slugPerfumeria, pagosHabilitados }) {
  return (
    <article className={estilos.tarjeta}>
      <div className={estilos.imagen}>
        {/* alt vacío: el nombre está escrito justo debajo (FotoProducto). */}
        <FotoProducto producto={producto} alt="" anchos={[300, 600]} sizes={SIZES} />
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
        <div className={estilos.compra}>
          <BotonesCompra
            producto={producto}
            slugPerfumeria={slugPerfumeria}
            pagosHabilitados={pagosHabilitados}
            soloAgregar
          />
        </div>
      </div>
    </article>
  );
}
