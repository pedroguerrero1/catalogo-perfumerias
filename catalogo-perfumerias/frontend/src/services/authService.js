import { llamarApi } from "./api";

// Login del panel (D-002, D-027). Devuelve el JWT; si las credenciales no sirven, llamarApi lanza ErrorApi 401.
export async function iniciarSesion(email, contrasena) {
  const { token } = await llamarApi("/api/auth/login", {
    metodo: "POST",
    cuerpo: { email, contrasena },
  });
  return token;
}
