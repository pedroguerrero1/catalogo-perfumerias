package com.catalogoperfumerias.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;

/**
 * Genera el código público del pedido: 10 caracteres aleatorios, como "K7MQ4XHT2P".
 *
 * Es lo único que protege la página /{slug}/pedido/{codigo}, así que no puede ser secuencial ni adivinable:
 * SecureRandom, y 31^10 (unos 800 billones) de combinaciones. El alfabeto deja afuera 0/O y 1/I/L,
 * que se confunden al dictar el código por WhatsApp.
 */
@Component
public class GeneradorCodigoPedido {

    static final String ALFABETO = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    static final int LARGO = 10;

    // Con tantas combinaciones, chocar una vez ya es casi imposible: si choca 5 seguidas, algo anda mal.
    static final int INTENTOS = 5;

    private final RandomGenerator aleatorio;

    public GeneradorCodigoPedido() {
        this(new SecureRandom());
    }

    /** Con un generador a elección: los tests usan uno con semilla para repetir resultados. */
    GeneradorCodigoPedido(RandomGenerator aleatorio) {
        this.aleatorio = aleatorio;
    }

    /**
     * Un código que todavía no existe. La columna es UNIQUE igual, como última barrera
     * si dos pedidos simultáneos sacaran el mismo código.
     *
     * @param existe true si el código ya está usado (en cualquier perfumería)
     */
    public String generarUnico(Predicate<String> existe) {
        for (int intento = 0; intento < INTENTOS; intento++) {
            String codigo = generar();
            if (!existe.test(codigo)) {
                return codigo;
            }
        }
        throw new IllegalStateException("No se pudo generar un código de pedido libre en " + INTENTOS + " intentos");
    }

    private String generar() {
        StringBuilder codigo = new StringBuilder(LARGO);
        for (int i = 0; i < LARGO; i++) {
            codigo.append(ALFABETO.charAt(aleatorio.nextInt(ALFABETO.length())));
        }
        return codigo.toString();
    }
}
