// Imágenes del panel (D-003): la foto de un producto y el logo de la perfumería.
// llamar es llamarApiConSesion de SesionContext (D-030). Las dos rutas aceptan POST (subir o reemplazar)
// y DELETE (quitar), y responden el recurso actualizado: el producto o la configuración.

// Mismo límite que spring.servlet.multipart.max-file-size en el backend, que es quien decide.
// Acá solo sirve para avisar antes de esperar la subida de un archivo que igual se va a rechazar.
export const TAMANIO_MAXIMO_IMAGEN = 5 * 1024 * 1024;
export const TIPOS_IMAGEN = "image/jpeg,image/png,image/webp";

export function rutaImagenProducto(id) {
  return `/api/admin/productos/${id}/imagen`;
}

export const RUTA_LOGO = "/api/admin/perfumeria/logo";

// El backend espera el archivo en la parte "archivo" de un multipart/form-data.
export function subirImagen(llamar, ruta, archivo) {
  const formulario = new FormData();
  formulario.append("archivo", archivo);
  return llamar(ruta, { metodo: "POST", cuerpo: formulario });
}

export function quitarImagen(llamar, ruta) {
  return llamar(ruta, { metodo: "DELETE" });
}
