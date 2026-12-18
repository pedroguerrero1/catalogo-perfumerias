package com.catalogoperfumerias.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Traducción del "status" de Mercado Pago al estado de un pago (modelo-datos.md, "pagos"). */
class EstadoPagoTest {

    @ParameterizedTest
    @CsvSource({
            "pending, PENDIENTE",
            "in_process, EN_PROCESO",
            "authorized, EN_PROCESO",
            "approved, APROBADO",
            "rejected, RECHAZADO",
            "cancelled, CANCELADO",
            "refunded, REEMBOLSADO",
            "charged_back, CONTRACARGO",
            "in_mediation, EN_MEDIACION"
    })
    void traduceCadaEstadoDeMercadoPago(String status, EstadoPago esperado) {
        assertThat(EstadoPago.desdeMercadoPago(status)).isEqualTo(esperado);
    }

    @Test
    void todosLosEstadosTienenAlgunStatusQueLosProduce() {
        // Si se agrega un estado a la tabla y al enum, tiene que tener su traducción.
        for (EstadoPago estado : EstadoPago.values()) {
            assertThat(Stream.of("pending", "in_process", "authorized", "approved", "rejected",
                            "cancelled", "refunded", "charged_back", "in_mediation")
                    .map(EstadoPago::desdeMercadoPago))
                    .contains(estado);
        }
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"APPROVED", "pagado", "expired"})
    void unStatusDesconocidoFallaEnLugarDeInventarUnEstado(String status) {
        assertThatThrownBy(() -> EstadoPago.desdeMercadoPago(status))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("desconocido");
    }
}
