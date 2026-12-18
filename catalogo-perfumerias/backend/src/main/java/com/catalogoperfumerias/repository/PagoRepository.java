package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.Pago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    /**
     * Para el upsert del webhook (modelo-datos.md, paso 3.4): si el pago ya está guardado se actualiza, si no se crea.
     * Sin perfumería a propósito, como existsByCodigo en pedidos: mp_pago_id es único en toda la tabla, así que un
     * pago guardado para otra perfumería también tiene que aparecer (el webhook lo descarta comparando la perfumería).
     */
    Optional<Pago> findByMpPagoId(String mpPagoId);

    // Detalle del pedido en el panel, en el orden en que llegaron. Con la perfumería, como toda consulta del panel.
    List<Pago> findByPedidoIdAndPerfumeriaIdOrderByIdAsc(Long pedidoId, Long perfumeriaId);
}
