package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.Pedido;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

// Toda consulta filtra por perfumería (ver MarcaRepository).
public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    // Detalle del panel. Trae los items en el mismo SELECT: el detalle siempre los muestra.
    @EntityGraph(attributePaths = "items")
    Optional<Pedido> findByIdAndPerfumeriaId(Long id, Long perfumeriaId);

    // Listado del panel, con o sin filtro de estado. Usan el índice idx_pedidos_panel (perfumeria_id, estado, creado_en).
    // Sin EntityGraph: el resumen no muestra los items.
    Page<Pedido> findByPerfumeriaId(Long perfumeriaId, Pageable pageable);

    Page<Pedido> findByPerfumeriaIdAndEstado(Long perfumeriaId, EstadoPedido estado, Pageable pageable);

    /**
     * Para cambiar el estado: SELECT ... FOR UPDATE. Si el webhook de Mercado Pago (Etapa 13) procesa el mismo pedido
     * al mismo tiempo, una transacción espera a la otra y la segunda ve el estado ya cambiado: el admin no puede
     * cancelar un pedido que en ese instante se está marcando como pagado.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Pedido p WHERE p.id = :id AND p.perfumeria.id = :perfumeriaId")
    Optional<Pedido> buscarParaActualizar(Long id, Long perfumeriaId);

    // Página pública del pedido (/{slug}/pedido/{codigo}).
    // El código es único en toda la tabla, pero se busca igual con la perfumería:
    // un código válido con el slug de otra perfumería responde 404.
    @EntityGraph(attributePaths = "items")
    Optional<Pedido> findByCodigoAndPerfumeriaId(String codigo, Long perfumeriaId);

    /**
     * Webhook de Mercado Pago (modelo-datos.md, paso 3.5): el pedido del external_reference, bloqueado con
     * SELECT ... FOR UPDATE. Si el mismo aviso llega dos veces a la vez, el segundo espera a que termine el primero
     * y ve el pedido ya procesado. Con la perfumería del webhook: un código de otra perfumería no se encuentra.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Pedido p WHERE p.codigo = :codigo AND p.perfumeria.id = :perfumeriaId")
    Optional<Pedido> buscarPorCodigoParaActualizar(String codigo, Long perfumeriaId);

    /**
     * Vencimiento (D-016): pasa a VENCIDO los pedidos sin pagar cuyo plazo ya pasó, en un solo UPDATE.
     * No filtra por perfumería a propósito: la corre la tarea programada para todas, no un usuario.
     * Un UPDATE masivo no pasa por las entidades: actualizado_en lo pone la base (ON UPDATE CURRENT_TIMESTAMP).
     *
     * @return cuántos pedidos vencieron
     */
    @Modifying
    @Query("""
            UPDATE Pedido p
            SET p.estado = com.catalogoperfumerias.entity.EstadoPedido.VENCIDO
            WHERE p.estado = com.catalogoperfumerias.entity.EstadoPedido.PENDIENTE_PAGO
              AND p.venceEn <= :ahora""")
    int vencerPendientes(LocalDateTime ahora);

    /**
     * Guarda la preferencia de Checkout Pro del pedido (D-038), solo si todavía no tiene una: si dos pestañas
     * pagan el mismo pedido a la vez, queda la primera y la segunda no la pisa.
     * Un UPDATE directo: no hace falta cargar el pedido para cambiar una columna.
     *
     * @return 1 si la guardó, 0 si el pedido ya tenía una
     */
    @Modifying
    @Query("UPDATE Pedido p SET p.mpPreferenciaId = :preferenciaId WHERE p.id = :id AND p.mpPreferenciaId IS NULL")
    int guardarPreferencia(Long id, String preferenciaId);

    // Para que el generador descarte un código que ya existe (cualquier perfumería: la columna es UNIQUE global).
    boolean existsByCodigo(String codigo);
}
