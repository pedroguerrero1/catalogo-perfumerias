"use client";

import { createContext, useCallback, useContext, useMemo, useSyncExternalStore } from "react";
import { ErrorApi, llamarApi } from "@/services/api";
import { iniciarSesion as pedirToken } from "@/services/authService";

// Sesión del panel: el JWT vive en localStorage (D-002). Esto es comodidad para el usuario;
// la seguridad la pone el backend, que valida el token en cada request.

const CLAVE_TOKEN = "catalogo-perfumerias.token";
// localStorage avisa los cambios hechos en otras pestañas ("storage"), pero no los de la propia:
// este evento avisa los de esta pestaña.
const EVENTO_SESION = "catalogo-perfumerias.sesion";

function suscribirse(avisar) {
  window.addEventListener("storage", avisar);
  window.addEventListener(EVENTO_SESION, avisar);
  return () => {
    window.removeEventListener("storage", avisar);
    window.removeEventListener(EVENTO_SESION, avisar);
  };
}

function leerToken() {
  return localStorage.getItem(CLAVE_TOKEN);
}

// En el servidor no hay localStorage: undefined significa "todavía no se sabe si hay sesión".
function leerTokenEnServidor() {
  return undefined;
}

function guardarToken(token) {
  if (token) {
    localStorage.setItem(CLAVE_TOKEN, token);
  } else {
    localStorage.removeItem(CLAVE_TOKEN);
  }
  window.dispatchEvent(new Event(EVENTO_SESION));
}

const SesionContext = createContext(null);

export function SesionProvider({ children }) {
  // useSyncExternalStore lee localStorage sin un useEffect + setState, y vuelve a leer ante cada aviso:
  // cerrar sesión en una pestaña la cierra en todas.
  const token = useSyncExternalStore(suscribirse, leerToken, leerTokenEnServidor);

  const iniciarSesion = useCallback(async (email, contrasena) => {
    guardarToken(await pedirToken(email, contrasena));
  }, []);

  const cerrarSesion = useCallback(() => {
    guardarToken(null);
  }, []);

  // Llamada a /api/admin/** con el token. Un 401 significa token vencido o usuario desactivado:
  // se cierra la sesión y la protección del panel manda al login.
  const llamarApiConSesion = useCallback(async (ruta, opciones = {}) => {
    try {
      return await llamarApi(ruta, { ...opciones, token: leerToken() });
    } catch (error) {
      if (error instanceof ErrorApi && error.status === 401) {
        guardarToken(null);
      }
      throw error;
    }
  }, []);

  const valor = useMemo(
    () => ({ token, cargando: token === undefined, iniciarSesion, cerrarSesion, llamarApiConSesion }),
    [token, iniciarSesion, cerrarSesion, llamarApiConSesion],
  );

  return <SesionContext.Provider value={valor}>{children}</SesionContext.Provider>;
}

export function useSesion() {
  const sesion = useContext(SesionContext);
  if (!sesion) {
    throw new Error("useSesion se usa dentro de <SesionProvider> (app/admin/layout.jsx).");
  }
  return sesion;
}
