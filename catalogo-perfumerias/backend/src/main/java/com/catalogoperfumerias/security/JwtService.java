package com.catalogoperfumerias.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.io.DecodingException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.WeakKeyException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/**
 * Genera y valida los JWT del panel (D-002): firmados con HS256 y con el id del usuario en "sub".
 *
 * El token no lleva la perfumería ni el rol: JwtFiltro carga el usuario desde la base en cada petición
 * (y así rechaza a un usuario desactivado aunque su token siga vigente). Menos datos en el token,
 * menos datos que pueden quedar viejos.
 */
@Component
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private final SecretKey clave;
    private final Duration vencimiento;
    private final Clock reloj;
    private final JwtParser parser;

    @Autowired
    public JwtService(@Value("${jwt.secreto}") String secretoBase64,
                      @Value("${jwt.vencimiento}") Duration vencimiento) {
        this(secretoBase64, vencimiento, Clock.systemUTC());
    }

    /** Con un reloj a elección: los tests generan tokens "en el pasado" para probar el vencimiento. */
    JwtService(String secretoBase64, Duration vencimiento, Clock reloj) {
        this.clave = crearClave(secretoBase64);
        this.vencimiento = vencimiento;
        this.reloj = reloj;
        this.parser = Jwts.parser()
                // Exige un token firmado con esta clave. Un token sin firma (alg "none") o con otra clave falla.
                .verifyWith(clave)
                .clock(() -> Date.from(reloj.instant()))
                .build();
    }

    /** Token para el usuario indicado, que vence dentro de jwt.vencimiento (8 h). */
    public String generarToken(Long usuarioId) {
        Instant ahora = reloj.instant();
        return Jwts.builder()
                .subject(usuarioId.toString())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(vencimiento)))
                .signWith(clave)
                .compact();
    }

    /**
     * Id del usuario si el token es válido: firma correcta, sin vencer y con un "sub" numérico.
     * Cualquier otro caso devuelve vacío: para quien llama, un token inválido es lo mismo que no tener token
     * (decide la regla de la ruta: 401 en el panel, nada en el catálogo público).
     */
    public Optional<Long> obtenerUsuarioId(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            String sub = parser.parseSignedClaims(token).getPayload().getSubject();
            return Optional.of(Long.valueOf(sub));
        } catch (JwtException | IllegalArgumentException e) {
            // Vencido, firma inválida, malformado o "sub" que no es un número (NumberFormatException).
            // En debug: un token vencido es algo normal, no un error del servidor. Nunca se loguea el token.
            log.debug("Token rechazado: {}", e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Falla al arrancar si la clave falta, no es Base64 o es corta: mejor que la app no levante
     * a que firme tokens con una clave débil.
     */
    private static SecretKey crearClave(String secretoBase64) {
        if (secretoBase64 == null || secretoBase64.isBlank()) {
            throw new IllegalStateException("Falta la variable de entorno JWT_SECRETO");
        }
        try {
            // hmacShaKeyFor rechaza claves de menos de 256 bits (WeakKeyException).
            return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretoBase64));
        } catch (DecodingException | WeakKeyException e) {
            throw new IllegalStateException(
                    "JWT_SECRETO tiene que ser Base64 de al menos 32 bytes (openssl rand -base64 32)", e);
        }
    }
}
