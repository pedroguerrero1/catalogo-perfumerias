package com.catalogoperfumerias.service;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeneradorCodigoPedidoTest {

    private final GeneradorCodigoPedido generador = new GeneradorCodigoPedido();

    @Test
    void generaDiezCaracteresDelAlfabetoSinConfusos() {
        String codigo = generador.generarUnico(c -> false);

        assertThat(codigo).hasSize(10).matches("[" + GeneradorCodigoPedido.ALFABETO + "]+");
        assertThat(GeneradorCodigoPedido.ALFABETO).doesNotContain("0", "O", "1", "I", "L");
    }

    @Test
    void noRepiteCodigosEnMilGeneraciones() {
        Set<String> codigos = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            codigos.add(generador.generarUnico(c -> false));
        }

        assertThat(codigos).hasSize(1000);
    }

    @Test
    void siElCodigoExisteGeneraOtro() {
        Set<String> usados = new HashSet<>();
        // Marca como usado el primer código que se pruebe: el segundo tiene que ser distinto.
        String codigo = generador.generarUnico(c -> usados.isEmpty() && usados.add(c));

        assertThat(usados).hasSize(1).doesNotContain(codigo);
    }

    @Test
    void siSiempreChocaSeRindeEnVezDeQuedarseEnUnBucle() {
        assertThatThrownBy(() -> generador.generarUnico(c -> true))
                .isInstanceOf(IllegalStateException.class);
    }
}
