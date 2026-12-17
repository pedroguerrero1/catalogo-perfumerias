// Cliente único de la API de Spring. Todas las llamadas del frontend pasan por acá,
// así la URL, los headers y el manejo de errores se escriben una sola vez.

const MENSAJE_SIN_CONEXION = "No se pudo conectar con el servidor. Probá de nuevo en unos minutos.";
const MENSAJE_ERROR_INESPERADO = "Ocurrió un error inesperado. Probá de nuevo en unos minutos.";

// Error de una llamada a la API. Lleva lo que el frontend necesita para mostrarlo.
// status 0 significa que no hubo respuesta (servidor caído, sin internet).
export class ErrorApi extends Error {
  constructor({ status, mensaje, errores = {} }) {
    super(mensaje);
    this.name = "ErrorApi";
    this.status = status;
    // Errores de validación por campo, ej.: { nombre: "no debe estar vacío" } (D-023).
    this.errores = errores;
  }
}

// En el servidor de Next (catálogo público) se usa API_URL; en el navegador (panel), NEXT_PUBLIC_API_URL.
// NEXT_PUBLIC_API_URL se escribe completa a propósito: Next la reemplaza por su valor al hacer el build
// solo si aparece literal en el código.
function urlBase() {
  const enServidor = typeof window === "undefined";
  const url = enServidor ? process.env.API_URL : process.env.NEXT_PUBLIC_API_URL;
  if (!url) {
    const variable = enServidor ? "API_URL" : "NEXT_PUBLIC_API_URL";
    throw new Error(`Falta la variable de entorno ${variable} (ver frontend/.env.example).`);
  }
  return url.replace(/\/+$/, "");
}

// Convierte una respuesta de error en ErrorApi. El backend responde ProblemDetail (D-023):
// { title, status, detail, errores? }. Si el cuerpo no es JSON (ej.: un proxy caído), se usa un mensaje genérico.
async function crearErrorApi(respuesta) {
  let problema = {};
  try {
    problema = await respuesta.json();
  } catch {
    // El cuerpo no era JSON: queda el mensaje genérico.
  }
  return new ErrorApi({
    status: respuesta.status,
    mensaje: problema.detail || problema.title || MENSAJE_ERROR_INESPERADO,
    errores: problema.errores,
  });
}

// Llama a la API y devuelve el JSON de la respuesta, o null si no tiene cuerpo (204).
// ruta: empieza con "/", ej.: "/api/publico/lumiere".
// opciones.metodo: GET por defecto. opciones.cuerpo: objeto que se manda como JSON, o un FormData
// para subir archivos (imágenes del panel), que se manda tal cual.
// opciones.token: JWT del panel (D-002); las rutas públicas no lo llevan.
export async function llamarApi(ruta, { metodo = "GET", cuerpo, token } = {}) {
  const headers = { Accept: "application/json" };
  // Con FormData no se pone Content-Type: el navegador escribe multipart/form-data con su separador (boundary).
  const esFormulario = cuerpo instanceof FormData;
  if (cuerpo !== undefined && !esFormulario) {
    headers["Content-Type"] = "application/json";
  }
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  // Fuera del try: si falta la variable de entorno es un error de configuración, no de conexión.
  const url = urlBase() + ruta;

  let respuesta;
  try {
    respuesta = await fetch(url, {
      method: metodo,
      headers,
      body: cuerpo === undefined || esFormulario ? cuerpo : JSON.stringify(cuerpo),
      // Siempre datos frescos: el MVP no cachea respuestas (D-001).
      cache: "no-store",
    });
  } catch {
    // fetch solo se rechaza cuando no hubo respuesta. Un 4xx o 5xx no cae acá: llega como respuesta.
    throw new ErrorApi({ status: 0, mensaje: MENSAJE_SIN_CONEXION });
  }

  if (!respuesta.ok) {
    throw await crearErrorApi(respuesta);
  }
  if (respuesta.status === 204) {
    return null;
  }
  return respuesta.json();
}

// Para pedir un recurso que puede no existir (perfumería, categoría o producto por slug):
// devuelve null si la API responde 404, que el catálogo convierte en notFound().
// Cualquier otro error (sin conexión, 500) se propaga: no es "no existe" y lo muestra app/error.jsx (D-029).
export async function llamarApiSiExiste(ruta) {
  try {
    return await llamarApi(ruta);
  } catch (error) {
    if (error instanceof ErrorApi && error.status === 404) {
      return null;
    }
    throw error;
  }
}
