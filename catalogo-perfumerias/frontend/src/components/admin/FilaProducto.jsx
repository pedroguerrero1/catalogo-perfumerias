"use client";

import { useState } from "react";
import Link from "next/link";
import { useSesion } from "@/context/SesionContext";
import { cambiarActivo, cambiarPrecio, cambiarStock } from "@/services/productosPanelService";
import CampoRapido from "./CampoRapido";
import estilos from "./ListaProductos.module.css";

// Una fila de la grilla de productos, con los cambios rápidos de precio, stock y visibilidad.
// Cada cambio devuelve el producto actualizado y se lo pasa a alActualizar, que reemplaza la fila
// sin volver a pedir la lista: así la fila no salta de lugar aunque el orden sea por stock o precio.
export default function FilaProducto({ producto, alActualizar }) {
  const { llamarApiConSesion } = useSesion();
  const [cambiandoActivo, setCambiandoActivo] = useState(false);
  const [errorActivo, setErrorActivo] = useState(null);

  const nombreCompleto = `${producto.marca.nombre} ${producto.nombre}`;

  async function guardar(cambiar, valor) {
    const actualizado = await cambiar(llamarApiConSesion, producto.id, valor);
    alActualizar(actualizado);
    return actualizado;
  }

  async function alternarActivo() {
    setCambiandoActivo(true);
    setErrorActivo(null);
    try {
      await guardar(cambiarActivo, !producto.activo);
    } catch (e) {
      setErrorActivo(e.message);
    } finally {
      setCambiandoActivo(false);
    }
  }

  return (
    <tr className={producto.activo ? undefined : estilos.oculto}>
      <td>
        {/* El nombre lleva al formulario completo; los cambios rápidos se hacen acá mismo. */}
        <Link href={`/admin/productos/${producto.id}`} className={estilos.nombre}>
          {nombreCompleto}
        </Link>
        <span className={estilos.detalle}>
          {producto.tipoProducto.nombre} · {producto.mililitros} ml · {producto.categoria.nombre}
        </span>
      </td>
      <td>
        <CampoRapido
          etiqueta={`Precio de ${nombreCompleto}`}
          campo="precio"
          valorInicial={producto.precio}
          paso="0.01"
          alGuardar={(valor) => guardar(cambiarPrecio, valor)}
        />
      </td>
      <td>
        <CampoRapido
          etiqueta={`Stock de ${nombreCompleto}`}
          campo="stock"
          valorInicial={producto.stock}
          alGuardar={(valor) => guardar(cambiarStock, valor)}
        />
        {producto.stock === 0 && <span className={estilos.sinStock}>Sin stock</span>}
      </td>
      <td>
        <label className={estilos.visible}>
          <input
            type="checkbox"
            checked={producto.activo}
            onChange={alternarActivo}
            disabled={cambiandoActivo}
            aria-label={`Visible en el catálogo: ${nombreCompleto}`}
          />
          <span aria-hidden="true">{producto.activo ? "Sí" : "No"}</span>
        </label>
        {errorActivo && (
          <span role="alert" className={estilos.error}>
            {errorActivo}
          </span>
        )}
      </td>
    </tr>
  );
}
