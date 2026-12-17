package com.catalogoperfumerias.config;

import com.cloudinary.Cloudinary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cliente de Cloudinary (D-003), configurado con la variable de entorno CLOUDINARY_URL.
 *
 * La URL junta las tres credenciales: cloudinary://API_KEY:API_SECRET@CLOUD_NAME (está en el panel de
 * Cloudinary). Igual que JWT_SECRETO, sin ella la aplicación no arranca: un fallo al iniciar se ve enseguida,
 * uno al subir la primera imagen recién lo descubre el cliente.
 */
@Configuration
public class CloudinaryConfig {

    private static final String PREFIJO = "cloudinary://";

    @Bean
    public Cloudinary cloudinary(@Value("${cloudinary.url}") String url) {
        // El mensaje nunca incluye la URL: lleva la clave secreta y terminaría en el log.
        if (url == null || !url.startsWith(PREFIJO) || !url.contains("@")) {
            throw new IllegalStateException(
                    "CLOUDINARY_URL tiene que tener el formato cloudinary://API_KEY:API_SECRET@CLOUD_NAME "
                            + "(ver backend/.env.example)");
        }
        Cloudinary cloudinary = new Cloudinary(url);
        // URLs https: el catálogo se sirve con HTTPS y una imagen http sería contenido mixto.
        cloudinary.config.secure = true;
        return cloudinary;
    }
}
