package com.catalogoperfumerias.service;

import com.catalogoperfumerias.repository.PedidoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * Cada minuto pasa a VENCIDO los pedidos sin pagar con más de 30 minutos (D-016).
 * Usa @Scheduled, que viene con Spring: sin dependencias nuevas (modelo-datos.md, paso 5 del flujo).
 *
 * Vencer no toca el stock: nunca se descontó (D-017). Si Mercado Pago aprueba un pago tarde, el webhook
 * acepta el pedido VENCIDO igual que uno pendiente (Etapa 13), así que correr un minuto tarde no pierde ventas.
 */
@Component
public class VencimientoPedidosTarea {

    private static final Logger log = LoggerFactory.getLogger(VencimientoPedidosTarea.class);

    private final PedidoRepository pedidoRepository;
    private final Clock reloj;

    public VencimientoPedidosTarea(PedidoRepository pedidoRepository, Clock reloj) {
        this.pedidoRepository = pedidoRepository;
        this.reloj = reloj;
    }

    // fixedDelay: la próxima corrida empieza un minuto después de que termina la anterior, nunca se pisan.
    @Scheduled(fixedDelay = 1, initialDelay = 1, timeUnit = TimeUnit.MINUTES)
    @Transactional
    public void vencerPendientes() {
        int vencidos = pedidoRepository.vencerPendientes(LocalDateTime.now(reloj));
        if (vencidos > 0) {
            log.info("Pedidos vencidos sin pago: {}", vencidos);
        }
    }
}
