package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.EstadoPago;
import com.catalogoperfumerias.entity.Pago;
import com.catalogoperfumerias.entity.Pedido;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.entity.TipoEntrega;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pagos contra MySQL (catalogo_test) con el esquema de la V3: que la entidad coincida con la tabla
 * y que mp_pago_id sea único, la base de la idempotencia del webhook. Cada test se deshace al final.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class PagoRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private PagoRepository pagoRepository;

    private Perfumeria perfumeria;
    private Pedido pedido;

    @BeforeEach
    void crearUnPedido() {
        perfumeria = new Perfumeria();
        perfumeria.setSlug("test-pagos");
        perfumeria.setNombre("Perfumería test-pagos");
        em.persist(perfumeria);

        // Sin items: para los pagos alcanza con el pedido.
        pedido = new Pedido();
        pedido.setPerfumeria(perfumeria);
        pedido.setCodigo("TESTPAGO01");
        pedido.setCompradorNombre("Ana Pérez");
        pedido.setCompradorEmail("ana@test.com");
        pedido.setCompradorTelefono("5491122334455");
        pedido.setTipoEntrega(TipoEntrega.RETIRO);
        pedido.setTotal(new BigDecimal("150000.00"));
        pedido.setVenceEn(LocalDateTime.now().plusMinutes(30));
        em.persist(pedido);
        em.flush();
    }

    @Test
    void guardaYEncuentraUnPagoPorSuIdDeMercadoPago() {
        LocalDateTime aprobado = LocalDateTime.of(2026, 12, 18, 10, 15, 30);
        Pago pago = pago("1234567890", EstadoPago.APROBADO);
        pago.setEstadoDetalle("accredited");
        pago.setMedioPago("visa");
        pago.setAprobadoEn(aprobado);
        pagoRepository.saveAndFlush(pago);
        em.clear();

        Pago leido = pagoRepository.findByMpPagoId("1234567890").orElseThrow();

        assertThat(leido.getEstado()).isEqualTo(EstadoPago.APROBADO);
        assertThat(leido.getMonto()).isEqualByComparingTo("150000.00");
        assertThat(leido.getEstadoDetalle()).isEqualTo("accredited");
        assertThat(leido.getMedioPago()).isEqualTo("visa");
        assertThat(leido.getAprobadoEn()).isEqualTo(aprobado);
        assertThat(leido.getPedido().getId()).isEqualTo(pedido.getId());
        assertThat(leido.getPerfumeria().getId()).isEqualTo(perfumeria.getId());
    }

    @Test
    void unIdQueNoEstaGuardadoNoEncuentraNada() {
        assertThat(pagoRepository.findByMpPagoId("0000000000")).isEmpty();
    }

    @Test
    void elMismoPagoDeMercadoPagoNoSePuedeGuardarDosVeces() {
        // uk_pagos_mp_pago_id: si dos avisos del mismo pago se procesaran a la vez, la base frena el segundo.
        pagoRepository.saveAndFlush(pago("1234567890", EstadoPago.PENDIENTE));

        assertThatThrownBy(() -> pagoRepository.saveAndFlush(pago("1234567890", EstadoPago.APROBADO)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void unPedidoPuedeTenerVariosPagos() {
        // Uno rechazado y después uno aprobado (modelo-datos.md).
        pagoRepository.saveAndFlush(pago("1111111111", EstadoPago.RECHAZADO));
        pagoRepository.saveAndFlush(pago("2222222222", EstadoPago.APROBADO));

        assertThat(pagoRepository.findByMpPagoId("1111111111")).isPresent();
        assertThat(pagoRepository.findByMpPagoId("2222222222")).isPresent();
    }

    @Test
    void losPagosDeUnPedidoSeListanEnOrdenDeLlegadaYSoloConSuPerfumeria() {
        pagoRepository.saveAndFlush(pago("1111111111", EstadoPago.RECHAZADO));
        pagoRepository.saveAndFlush(pago("2222222222", EstadoPago.APROBADO));

        assertThat(pagoRepository.findByPedidoIdAndPerfumeriaIdOrderByIdAsc(pedido.getId(), perfumeria.getId()))
                .extracting(Pago::getMpPagoId).containsExactly("1111111111", "2222222222");
        // El id del pedido con otra perfumería no trae nada.
        Perfumeria otra = new Perfumeria();
        otra.setSlug("test-pagos-otra");
        otra.setNombre("Perfumería test-pagos-otra");
        em.persist(otra);
        assertThat(pagoRepository.findByPedidoIdAndPerfumeriaIdOrderByIdAsc(pedido.getId(), otra.getId())).isEmpty();
    }

    private Pago pago(String mpPagoId, EstadoPago estado) {
        Pago pago = new Pago();
        pago.setPerfumeria(perfumeria);
        pago.setPedido(pedido);
        pago.setMpPagoId(mpPagoId);
        pago.setEstado(estado);
        pago.setMonto(new BigDecimal("150000.00"));
        return pago;
    }
}
