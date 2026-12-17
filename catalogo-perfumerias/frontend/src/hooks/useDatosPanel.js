"use client";

import { useCallback, useEffect, useState } from "react";
import { useSesion } from "@/context/SesionContext";

// Carga datos de /api/admin/** con la sesión, para las pantallas del panel (D-035).
// Devuelve { datos, error, cargando, recargar }:
// - datos: la última respuesta que llegó bien. Mientras se recarga o se pide otra ruta (otra página
//   del listado) se siguen mostrando los anteriores, para que la pantalla no parpadee.
// - error: el ErrorApi de la última llamada, si falló. Un 401 ya lo resuelve la sesión (manda al login).
// - recargar: vuelve a pedir la misma ruta, ej.: después de crear o eliminar algo.
// Con ruta null no pide nada (ej.: el formulario de producto nuevo no tiene producto que cargar):
// los hooks no se pueden llamar de forma condicional, así que el "no pedir" lo resuelve el hook.
export function useDatosPanel(ruta) {
  const { llamarApiConSesion } = useSesion();
  const [version, setVersion] = useState(0);
  const [resultado, setResultado] = useState({ clave: null, datos: null, error: null });

  // Identifica cada pedido: cambia con la ruta y con cada recarga.
  const clave = `${version}:${ruta}`;

  useEffect(() => {
    if (ruta === null) {
      return undefined;
    }
    // Si la ruta cambia (o el componente se desmonta) antes de que llegue la respuesta,
    // esa respuesta ya no corresponde y se descarta.
    let vigente = true;
    llamarApiConSesion(ruta)
      .then((datos) => vigente && setResultado({ clave, datos, error: null }))
      .catch((error) => vigente && setResultado((anterior) => ({ clave, datos: anterior.datos, error })));
    return () => {
      vigente = false;
    };
  }, [clave, ruta, llamarApiConSesion]);

  const recargar = useCallback(() => setVersion((anterior) => anterior + 1), []);

  // Se está cargando mientras el último resultado guardado no es el del pedido actual.
  // Calcularlo así evita un setState dentro del efecto solo para marcar "cargando".
  const cargando = ruta !== null && resultado.clave !== clave;

  return {
    datos: resultado.datos,
    error: cargando ? null : resultado.error,
    cargando,
    recargar,
  };
}
