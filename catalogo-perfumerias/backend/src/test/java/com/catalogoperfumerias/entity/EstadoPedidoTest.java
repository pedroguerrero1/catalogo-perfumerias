package com.catalogoperfumerias.entity;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Las transiciones del panel salen del diagrama de modelo-datos.md: estas tres y ninguna más. */
class EstadoPedidoTest {

    @Test
    void elAdminSoloPuedeCancelarEntregarYResolverUnaRevision() {
        List<String> permitidos = new ArrayList<>();
        for (EstadoPedido origen : EstadoPedido.values()) {
            for (EstadoPedido destino : EstadoPedido.values()) {
                if (origen.admiteCambioDelAdminA(destino)) {
                    permitidos.add(origen + " → " + destino);
                }
            }
        }

        // Probar todas las combinaciones (7 × 7) asegura que no se cuele ningún cambio de más,
        // como marcar pagado un pedido pendiente: eso lo hace solo el webhook de Mercado Pago.
        assertThat(permitidos).containsExactlyInAnyOrder(
                "PENDIENTE_PAGO → CANCELADO",
                "PAGADO → ENTREGADO",
                "REQUIERE_REVISION → PAGADO");
    }
}
