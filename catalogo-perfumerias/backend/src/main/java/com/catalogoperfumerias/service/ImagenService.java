package com.catalogoperfumerias.service;

import com.catalogoperfumerias.exception.ImagenInvalidaException;
import com.catalogoperfumerias.exception.ServicioImagenesException;
import com.cloudinary.Cloudinary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;

/**
 * Sube y borra imágenes en Cloudinary (D-003). Es el único lugar que conoce el SDK:
 * los services de productos y perfumería reciben la URL y el id, y en sus tests esto se simula.
 *
 * El tamaño máximo (5 MB) lo controla Spring al recibir el archivo (spring.servlet.multipart en
 * application.yml): un archivo más grande ni siquiera llega a este service.
 *
 * Las imágenes que dejan de usarse no se borran en el momento: el service que las reemplaza publica
 * ImagenDescartada y se borran recién cuando la transacción se confirma (alDescartarse).
 */
@Service
public class ImagenService {

    private static final Logger log = LoggerFactory.getLogger(ImagenService.class);

    static final String FORMATO_INVALIDO = "La imagen tiene que ser JPG, PNG o WEBP";
    static final String ARCHIVO_VACIO = "Elegí una imagen para subir";

    // Primeros bytes de cada formato. El Content-Type y la extensión los decide quien sube el archivo,
    // así que no prueban nada: un PDF renombrado a .jpg los pasaría.
    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] RIFF = "RIFF".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] WEBP = "WEBP".getBytes(StandardCharsets.US_ASCII);

    private final Cloudinary cloudinary;

    public ImagenService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    /**
     * Lo que se guarda en la base: la URL para mostrarla y el id para borrarla después.
     *
     * @param url URL https de la imagen original; el frontend le agrega las transformaciones (D-003)
     * @param id  public_id de Cloudinary, con la carpeta incluida
     */
    public record ImagenSubida(String url, String id) {
    }

    /**
     * Evento: una imagen dejó de usarse (se reemplazó, se quitó o se eliminó su producto).
     *
     * @param id public_id de Cloudinary
     */
    public record ImagenDescartada(String id) {
    }

    /**
     * Valida y sube la imagen a perfumerias/{perfumeriaId}/{carpeta}. La carpeta por perfumería
     * deja ordenada la cuenta de Cloudinary y permite encontrar o borrar todo lo de un cliente.
     *
     * @param carpeta dentro de la perfumería, ej. "productos" o "logo"
     * @throws ImagenInvalidaException   vacío o no es JPG, PNG ni WEBP (400)
     * @throws ServicioImagenesException Cloudinary no pudo subirla (502)
     */
    public ImagenSubida subir(MultipartFile archivo, Long perfumeriaId, String carpeta) {
        byte[] contenido = leer(archivo);
        if (!esFormatoPermitido(contenido)) {
            throw new ImagenInvalidaException(FORMATO_INVALIDO);
        }
        Map<String, Object> opciones = Map.of(
                "folder", "perfumerias/" + perfumeriaId + "/" + carpeta,
                "resource_type", "image",
                // Segunda barrera: Cloudinary también rechaza cualquier otro formato.
                "allowed_formats", "jpg,png,webp");
        try {
            Map<?, ?> resultado = cloudinary.uploader().upload(contenido, opciones);
            return new ImagenSubida((String) resultado.get("secure_url"), (String) resultado.get("public_id"));
        } catch (IOException | RuntimeException ex) {
            // El SDK lanza IOException si no hay conexión y RuntimeException si Cloudinary responde con error
            // (ej. credenciales inválidas).
            throw new ServicioImagenesException("No se pudo subir la imagen a Cloudinary", ex);
        }
    }

    /**
     * Borra una imagen que ya no se usa (se reemplazó o se quitó). Si falla, solo queda en el log:
     * el admin ya cambió la imagen en la base, y una imagen huérfana en Cloudinary no rompe nada
     * (se puede limpiar después), mientras que cortar la operación le mostraría un error por algo
     * que sí se guardó.
     *
     * @param imagenId public_id de Cloudinary; null si no había imagen
     */
    public void borrar(String imagenId) {
        if (imagenId == null) {
            return;
        }
        try {
            // invalidate: que la CDN deje de servir la copia en caché.
            Map<?, ?> resultado = cloudinary.uploader().destroy(imagenId,
                    Map.of("resource_type", "image", "invalidate", true));
            if (!"ok".equals(resultado.get("result"))) {
                log.warn("Cloudinary no borró la imagen {}: {}", imagenId, resultado.get("result"));
            }
        } catch (IOException | RuntimeException ex) {
            log.warn("No se pudo borrar la imagen {} de Cloudinary", imagenId, ex);
        }
    }

    /**
     * Borra la imagen descartada solo si la transacción que la descartó se confirmó. Si se borrara antes
     * y la base fallara al guardar, el producto quedaría apuntando a una imagen que ya no existe.
     * Con rollback no se borra nada: la base sigue usando la imagen anterior.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alDescartarse(ImagenDescartada evento) {
        borrar(evento.id());
    }

    private static byte[] leer(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ImagenInvalidaException(ARCHIVO_VACIO);
        }
        try {
            return archivo.getBytes();
        } catch (IOException ex) {
            // El archivo ya lo recibió el servidor: no poder leerlo es un error nuestro (500), no del admin.
            throw new UncheckedIOException("No se pudo leer el archivo subido", ex);
        }
    }

    private static boolean esFormatoPermitido(byte[] contenido) {
        return empiezaCon(contenido, JPG, 0)
                || empiezaCon(contenido, PNG, 0)
                // WEBP: "RIFF", 4 bytes con el tamaño y "WEBP".
                || (empiezaCon(contenido, RIFF, 0) && empiezaCon(contenido, WEBP, 8));
    }

    private static boolean empiezaCon(byte[] contenido, byte[] firma, int desde) {
        return contenido.length >= desde + firma.length
                && Arrays.equals(contenido, desde, desde + firma.length, firma, 0, firma.length);
    }
}
