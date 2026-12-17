package com.catalogoperfumerias.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Prende las tareas @Scheduled (vencimiento de pedidos, VencimientoPedidosTarea).
 *
 * Se puede apagar con programacion.habilitada=false: el perfil de tests lo hace, para que ninguna tarea
 * cambie datos de catalogo_test en medio de un test. La tarea se prueba llamando a su método directamente.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "programacion.habilitada", havingValue = "true", matchIfMissing = true)
public class ProgramacionConfig {
}
