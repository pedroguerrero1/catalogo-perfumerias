// Imágenes de Cloudinary (D-003, D-037): la API devuelve la URL de la original y acá se le agrega la
// transformación. Cloudinary recorta, achica y elige formato (WEBP/AVIF) y calidad según el navegador.

const MARCA_UPLOAD = "/image/upload/";

// Recorte cuadrado con g_auto: Cloudinary elige la zona importante de la foto (el frasco) en vez del centro.
// f_auto y q_auto: el formato y la calidad que mejor le sirven a cada navegador.
const CUADRADO = "c_fill,g_auto,ar_1:1,f_auto,q_auto";

// Inserta la transformación después de /image/upload/. Una URL que no es de Cloudinary (o vacía)
// vuelve igual: la imagen se muestra sin optimizar antes que romperse.
export function transformar(url, transformacion) {
  if (!url) {
    return url;
  }
  let host;
  try {
    host = new URL(url).hostname;
  } catch {
    return url;
  }
  const posicion = url.indexOf(MARCA_UPLOAD);
  if (host !== "res.cloudinary.com" || posicion === -1) {
    return url;
  }
  const corte = posicion + MARCA_UPLOAD.length;
  return `${url.slice(0, corte)}${transformacion}/${url.slice(corte)}`;
}

// src y srcSet de una foto cuadrada: el navegador elige el ancho según la pantalla y el atributo sizes.
// src es el ancho más chico, para los navegadores que no entienden srcSet.
export function fotoCuadrada(url, anchos) {
  const version = (ancho) => transformar(url, `${CUADRADO},w_${ancho}`);
  return {
    src: version(anchos[0]),
    srcSet: anchos.map((ancho) => `${version(ancho)} ${ancho}w`).join(", "),
  };
}

// Logo: sin recortar (c_fit), con el alto fijo del encabezado. El doble de alto para pantallas de alta densidad.
export function logoParaEncabezado(url, alto) {
  return transformar(url, `c_fit,h_${alto * 2},f_auto,q_auto`);
}

// Open Graph: 1200 × 630 es lo que muestran WhatsApp, Facebook y X al compartir.
// JPG y no f_auto: algunos de esos servicios no leen WEBP ni AVIF. c_pad con fondo blanco no corta el frasco.
export const OPEN_GRAPH = { ancho: 1200, alto: 630 };

export function imagenOpenGraph(url) {
  return transformar(url, `c_pad,b_white,w_${OPEN_GRAPH.ancho},h_${OPEN_GRAPH.alto},f_jpg,q_auto`);
}
