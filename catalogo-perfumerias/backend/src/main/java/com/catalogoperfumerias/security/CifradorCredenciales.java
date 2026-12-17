package com.catalogoperfumerias.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Cifra y descifra las credenciales de Mercado Pago de cada perfumería (D-018) con AES-256-GCM,
 * solo con javax.crypto. La clave viene de CREDENCIALES_CLAVE: si alguien obtiene un dump de la base,
 * sin esa variable no obtiene los tokens.
 *
 * Formato guardado: Base64(IV de 12 bytes + texto cifrado + tag de 16 bytes).
 * El IV es aleatorio en cada cifrado: el mismo token cifrado dos veces da textos distintos, y no se puede
 * saber mirando la base si dos perfumerías tienen el mismo token. GCM además autentica: un texto alterado
 * o descifrado con otra clave falla, en lugar de devolver basura.
 */
@Component
public class CifradorCredenciales {

    private static final String ALGORITMO = "AES/GCM/NoPadding";
    private static final int BYTES_CLAVE = 32;      // AES-256
    private static final int BYTES_IV = 12;         // el tamaño recomendado para GCM
    private static final int BITS_TAG = 128;

    private final SecretKey clave;
    private final SecureRandom aleatorio = new SecureRandom();

    public CifradorCredenciales(@Value("${credenciales.clave}") String claveBase64) {
        this.clave = crearClave(claveBase64);
    }

    /** Texto plano → Base64 listo para guardar en la columna. */
    public String cifrar(String textoPlano) {
        byte[] iv = new byte[BYTES_IV];
        aleatorio.nextBytes(iv);
        try {
            Cipher cipher = Cipher.getInstance(ALGORITMO);
            cipher.init(Cipher.ENCRYPT_MODE, clave, new GCMParameterSpec(BITS_TAG, iv));
            byte[] cifrado = cipher.doFinal(textoPlano.getBytes(StandardCharsets.UTF_8));
            byte[] resultado = ByteBuffer.allocate(iv.length + cifrado.length).put(iv).put(cifrado).array();
            return Base64.getEncoder().encodeToString(resultado);
        } catch (GeneralSecurityException e) {
            // Con AES/GCM y una clave de 32 bytes no debería pasar en ninguna JVM.
            throw new IllegalStateException("No se pudo cifrar la credencial", e);
        }
    }

    /**
     * Base64 de la columna → texto plano. Si el texto fue alterado o se cifró con otra clave, falla:
     * es un error de configuración del servidor (clave cambiada), no algo que el usuario pueda arreglar.
     * El mensaje nunca incluye el texto, ni cifrado ni plano.
     */
    public String descifrar(String textoCifrado) {
        try {
            byte[] datos = Base64.getDecoder().decode(textoCifrado);
            if (datos.length <= BYTES_IV) {
                throw new IllegalStateException("La credencial cifrada está incompleta");
            }
            Cipher cipher = Cipher.getInstance(ALGORITMO);
            cipher.init(Cipher.DECRYPT_MODE, clave, new GCMParameterSpec(BITS_TAG, datos, 0, BYTES_IV));
            byte[] plano = cipher.doFinal(datos, BYTES_IV, datos.length - BYTES_IV);
            return new String(plano, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException | GeneralSecurityException e) {
            // IllegalArgumentException: no es Base64. AEADBadTagException (GeneralSecurityException): alterado u otra clave.
            throw new IllegalStateException(
                    "No se pudo descifrar la credencial: ¿cambió CREDENCIALES_CLAVE desde que se guardó?", e);
        }
    }

    /** Falla al arrancar si la clave falta, no es Base64 o no mide 32 bytes, igual que JwtService. */
    private static SecretKey crearClave(String claveBase64) {
        if (claveBase64 == null || claveBase64.isBlank()) {
            throw new IllegalStateException("Falta la variable de entorno CREDENCIALES_CLAVE");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(claveBase64);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("CREDENCIALES_CLAVE no es Base64 válido (openssl rand -base64 32)", e);
        }
        if (bytes.length != BYTES_CLAVE) {
            throw new IllegalStateException(
                    "CREDENCIALES_CLAVE tiene que ser Base64 de exactamente 32 bytes (openssl rand -base64 32)");
        }
        return new SecretKeySpec(bytes, "AES");
    }
}
