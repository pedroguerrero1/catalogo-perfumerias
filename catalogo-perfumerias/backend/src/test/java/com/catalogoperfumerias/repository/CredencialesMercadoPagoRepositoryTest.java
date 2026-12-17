package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.CredencialesMercadoPago;
import com.catalogoperfumerias.entity.ModoMercadoPago;
import com.catalogoperfumerias.entity.Perfumeria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Credenciales de Mercado Pago contra MySQL (catalogo_test) con el esquema de la V3:
 * que la entidad coincida con la tabla, el aislamiento entre perfumerías y una sola fila por perfumería.
 * Cada test se deshace al final.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class CredencialesMercadoPagoRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private CredencialesMercadoPagoRepository repository;

    private Perfumeria perfumeriaA;
    private Perfumeria perfumeriaB;
    private Perfumeria perfumeriaSinCredenciales;

    @BeforeEach
    void crearCredencialesDeDosPerfumerias() {
        perfumeriaA = crearPerfumeria("test-credenciales-a");
        perfumeriaB = crearPerfumeria("test-credenciales-b");
        perfumeriaSinCredenciales = crearPerfumeria("test-credenciales-c");
        em.persist(crearCredenciales(perfumeriaA, "token-a", ModoMercadoPago.PRUEBA));
        em.persist(crearCredenciales(perfumeriaB, "token-b", ModoMercadoPago.PRODUCCION));

        em.flush();
        em.clear();
    }

    @Test
    void cadaPerfumeriaObtieneSoloSusCredenciales() {
        CredencialesMercadoPago deA = repository.findByPerfumeriaId(perfumeriaA.getId()).orElseThrow();
        CredencialesMercadoPago deB = repository.findByPerfumeriaId(perfumeriaB.getId()).orElseThrow();

        assertThat(deA.getAccessTokenCifrado()).isEqualTo("token-a");
        assertThat(deA.getModo()).isEqualTo(ModoMercadoPago.PRUEBA);
        assertThat(deB.getAccessTokenCifrado()).isEqualTo("token-b");
        assertThat(deB.getModo()).isEqualTo(ModoMercadoPago.PRODUCCION);
    }

    @Test
    void unaPerfumeriaSinCredencialesNoEncuentraNada() {
        assertThat(repository.findByPerfumeriaId(perfumeriaSinCredenciales.getId())).isEmpty();
    }

    @Test
    void lasCredencialesNuevasArrancanInactivas() {
        // Sin activar, el catálogo no muestra los botones de compra (D-036).
        assertThat(repository.findByPerfumeriaId(perfumeriaA.getId()).orElseThrow().isActivo()).isFalse();
    }

    @Test
    void pagosHabilitadosSoloConCredencialesActivasDeEsaPerfumeria() {
        CredencialesMercadoPago deB = repository.findByPerfumeriaId(perfumeriaB.getId()).orElseThrow();
        deB.setActivo(true);
        repository.saveAndFlush(deB);

        assertThat(repository.existsByPerfumeriaIdAndActivoTrue(perfumeriaB.getId())).isTrue();
        // A tiene credenciales pero inactivas; C no tiene. Ninguna ve las activas de B.
        assertThat(repository.existsByPerfumeriaIdAndActivoTrue(perfumeriaA.getId())).isFalse();
        assertThat(repository.existsByPerfumeriaIdAndActivoTrue(perfumeriaSinCredenciales.getId())).isFalse();
    }

    @Test
    void unaPerfumeriaNoPuedeTenerDosFilas() {
        // uk_credenciales_mercadopago_perfumeria: guardar otra vez se resuelve actualizando la fila existente.
        // Con id IDENTITY el INSERT sale en el save, no al hacer flush.
        CredencialesMercadoPago segunda =
                crearCredenciales(em.find(Perfumeria.class, perfumeriaA.getId()), "token-a2", ModoMercadoPago.PRUEBA);

        assertThatThrownBy(() -> repository.saveAndFlush(segunda)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private Perfumeria crearPerfumeria(String slug) {
        Perfumeria perfumeria = new Perfumeria();
        perfumeria.setSlug(slug);
        perfumeria.setNombre("Perfumería " + slug);
        return em.persist(perfumeria);
    }

    private static CredencialesMercadoPago crearCredenciales(Perfumeria perfumeria, String token, ModoMercadoPago modo) {
        // El repositorio no cifra: guarda lo que recibe. Acá alcanza con un texto cualquiera.
        CredencialesMercadoPago credenciales = new CredencialesMercadoPago();
        credenciales.setPerfumeria(perfumeria);
        credenciales.setAccessTokenCifrado(token);
        credenciales.setWebhookSecretCifrado("secreto-" + token);
        credenciales.setModo(modo);
        return credenciales;
    }
}
