package com.catalogoperfumerias.service;

import com.catalogoperfumerias.repository.PedidoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.mockito.Mockito.verify;

/** Qué pedidos vencen lo prueba PedidoRepositoryTest contra MySQL: acá, que la tarea use la hora del reloj. */
@ExtendWith(MockitoExtension.class)
class VencimientoPedidosTareaTest {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-17T15:00:00Z"),
            ZoneId.of("America/Argentina/Buenos_Aires"));

    @Mock
    private PedidoRepository pedidoRepository;

    @Test
    void vencePendientesConLaHoraDelReloj() {
        new VencimientoPedidosTarea(pedidoRepository, RELOJ).vencerPendientes();

        // 15:00 UTC = 12:00 en Buenos Aires, la misma zona con la que se calculó vence_en.
        verify(pedidoRepository).vencerPendientes(LocalDateTime.of(2026, 12, 17, 12, 0));
    }
}
