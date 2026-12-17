import { useCallback, useMemo, useSyncExternalStore } from "react";
import {
  agregarProducto,
  calcularTotal,
  cambiarCantidad as cambiarCantidadEnItems,
  contarUnidades,
  leerCarrito,
  quitarProducto,
} from "@/utils/carrito";

// Carrito en el navegador (D-016): sin tabla en el backend y sin cuenta de cliente. Vive en localStorage,
// uno por perfumería: un pedido es de una sola, así que comprar en otra no mezcla los productos.
//
// Mismo patrón que SesionContext: useSyncExternalStore lee localStorage y vuelve a leer ante cada aviso.
// No hace falta un Provider: cada componente que usa el hook lee la misma clave, y el evento propio avisa a
// todos los de la pestaña (el contador del encabezado se actualiza al agregar desde la tarjeta).

const PREFIJO = "catalogo-perfumerias.carrito.";
// "storage" avisa los cambios de otras pestañas; este evento, los de la propia.
const EVENTO_CARRITO = "catalogo-perfumerias.carrito";

function suscribirse(avisar) {
  window.addEventListener("storage", avisar);
  window.addEventListener(EVENTO_CARRITO, avisar);
  return () => {
    window.removeEventListener("storage", avisar);
    window.removeEventListener(EVENTO_CARRITO, avisar);
  };
}

// En el servidor no hay localStorage: undefined significa "todavía no se leyó".
function leerEnServidor() {
  return undefined;
}

export function useCarrito(slugPerfumeria) {
  const clave = PREFIJO + slugPerfumeria;
  // Se guarda y se compara el texto, no el array: useSyncExternalStore necesita que la lectura devuelva
  // lo mismo mientras nada cambió, y un JSON.parse en cada lectura daría un array nuevo cada vez.
  const texto = useSyncExternalStore(suscribirse, () => localStorage.getItem(clave), leerEnServidor);
  const items = useMemo(() => leerCarrito(texto), [texto]);

  // Cada cambio parte de lo guardado en ese momento, no de lo último que se dibujó.
  const guardar = useCallback(
    (cambiar) => {
      const nuevos = cambiar(leerCarrito(localStorage.getItem(clave)));
      if (nuevos.length > 0) {
        localStorage.setItem(clave, JSON.stringify(nuevos));
      } else {
        localStorage.removeItem(clave);
      }
      window.dispatchEvent(new Event(EVENTO_CARRITO));
    },
    [clave],
  );

  const agregar = useCallback(
    (producto, cantidad = 1) => guardar((actuales) => agregarProducto(actuales, producto, cantidad)),
    [guardar],
  );
  const cambiarCantidad = useCallback(
    (productoId, cantidad) => guardar((actuales) => cambiarCantidadEnItems(actuales, productoId, cantidad)),
    [guardar],
  );
  const quitar = useCallback((productoId) => guardar((actuales) => quitarProducto(actuales, productoId)), [guardar]);
  const vaciar = useCallback(() => guardar(() => []), [guardar]);

  return {
    items,
    cargando: texto === undefined,
    unidades: contarUnidades(items),
    total: calcularTotal(items),
    agregar,
    cambiarCantidad,
    quitar,
    vaciar,
  };
}
