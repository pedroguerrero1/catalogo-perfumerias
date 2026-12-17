package com.catalogoperfumerias.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * El reloj que usan los services para "ahora" (vencimiento de pedidos). Inyectarlo en lugar de llamar a
 * LocalDateTime.now() deja que los tests fijen la hora y comprueben, por ejemplo, que un pedido vence a los 30 minutos.
 *
 * Zona del sistema, la misma que usa Hibernate para creado_en (@CreationTimestamp): las fechas del pedido
 * quedan comparables entre sí.
 */
@Configuration
public class RelojConfig {

    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }
}
