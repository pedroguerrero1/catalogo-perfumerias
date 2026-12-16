"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { useSesion } from "@/context/SesionContext";
import estilos from "./FormularioLogin.module.css";

// Formulario de login del panel. Las validaciones de verdad las hace el backend (D-023):
// acá solo se muestran sus mensajes.
export default function FormularioLogin() {
  const { token, iniciarSesion } = useSesion();
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [contrasena, setContrasena] = useState("");
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState(null);

  // Con sesión abierta no tiene sentido el login: al entrar, o apenas se inicia sesión, va al panel.
  useEffect(() => {
    if (token) {
      router.replace("/admin");
    }
  }, [token, router]);

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setError(null);
    try {
      await iniciarSesion(email, contrasena);
    } catch (e) {
      // 401: "Email o contraseña incorrectos". 400: el primer error por campo, ej. "El email es obligatorio".
      setError(Object.values(e.errores ?? {})[0] ?? e.message);
      setEnviando(false);
    }
  }

  return (
    <form onSubmit={enviar} noValidate className={estilos.formulario}>
      <div className={estilos.campo}>
        <label htmlFor="email">Email</label>
        <input
          id="email"
          type="email"
          autoComplete="username"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          className={estilos.entrada}
        />
      </div>

      <div className={estilos.campo}>
        <label htmlFor="contrasena">Contraseña</label>
        <input
          id="contrasena"
          type="password"
          autoComplete="current-password"
          value={contrasena}
          onChange={(e) => setContrasena(e.target.value)}
          className={estilos.entrada}
        />
      </div>

      {error && (
        <p role="alert" className={estilos.error}>
          {error}
        </p>
      )}

      <button type="submit" disabled={enviando} className="boton">
        {enviando ? "Ingresando…" : "Ingresar"}
      </button>
    </form>
  );
}
