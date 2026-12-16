import TarjetaProducto from "./TarjetaProducto";
import estilos from "./GrillaProductos.module.css";

// Grilla de productos del catálogo: 2 columnas en celulares, 3 en tablets y 4 en pantallas anchas.
// Es una lista (ul): el lector de pantalla anuncia cuántos productos hay.
export default function GrillaProductos({ productos, slugPerfumeria, mensajeVacio = "No hay productos para mostrar." }) {
  if (productos.length === 0) {
    return <p className={estilos.vacio}>{mensajeVacio}</p>;
  }
  return (
    <ul className={estilos.grilla}>
      {productos.map((producto) => (
        <li key={producto.id}>
          <TarjetaProducto producto={producto} slugPerfumeria={slugPerfumeria} />
        </li>
      ))}
    </ul>
  );
}
