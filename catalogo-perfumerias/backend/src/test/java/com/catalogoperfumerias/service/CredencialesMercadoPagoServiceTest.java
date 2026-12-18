package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.CredencialesMercadoPagoRequestDTO;
import com.catalogoperfumerias.dto.CredencialesMercadoPagoResponseDTO;
import com.catalogoperfumerias.entity.CredencialesMercadoPago;
import com.catalogoperfumerias.entity.ModoMercadoPago;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.exception.DatosInvalidosException;
import com.catalogoperfumerias.mapper.CredencialesMercadoPagoMapper;
import com.catalogoperfumerias.repository.CredencialesMercadoPagoRepository;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.security.CifradorCredenciales;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios de CredencialesMercadoPagoService: repositorios mockeados, mapper y cifrador reales
 * (con la clave de tests), así se comprueba que lo guardado está cifrado y se puede descifrar.
 */
@ExtendWith(MockitoExtension.class)
class CredencialesMercadoPagoServiceTest {

    private static final Long PERFUMERIA_A = 1L;
    private static final Long PERFUMERIA_B = 2L;
    private static final String CLAVE = "Y2xhdmUtZGUtdGVzdHMtY3JlZGVuY2lhbGVzLTMyYi4=";
    private static final String TOKEN = "APP_USR-1234567890123456-121712-abcdef0123456789-123456789";
    private static final String SECRETO = "secreto-del-webhook-de-prueba";

    @Mock
    private CredencialesMercadoPagoRepository credencialesRepository;

    @Mock
    private PerfumeriaRepository perfumeriaRepository;

    private final CifradorCredenciales cifrador = new CifradorCredenciales(CLAVE);

    private CredencialesMercadoPagoService service;

    @BeforeEach
    void setUp() {
        service = new CredencialesMercadoPagoService(credencialesRepository, perfumeriaRepository,
                new CredencialesMercadoPagoMapper(), cifrador);
    }

    @Nested
    class Obtener {

        @Test
        void sinCredencialesCargadasRespondeSinConfigurar() {
            when(credencialesRepository.findByPerfumeriaId(PERFUMERIA_A)).thenReturn(Optional.empty());

            assertThat(service.obtener(PERFUMERIA_A)).isEqualTo(CredencialesMercadoPagoResponseDTO.sinConfigurar());
        }

        @Test
        void conCredencialesDevuelveSoloConfiguradoModoYActivo() {
            CredencialesMercadoPago guardadas = guardadas(PERFUMERIA_A, ModoMercadoPago.PRODUCCION, true);
            when(credencialesRepository.findByPerfumeriaId(PERFUMERIA_A)).thenReturn(Optional.of(guardadas));

            CredencialesMercadoPagoResponseDTO respuesta = service.obtener(PERFUMERIA_A);

            assertThat(respuesta).isEqualTo(new CredencialesMercadoPagoResponseDTO(true, ModoMercadoPago.PRODUCCION, true));
            // Aislamiento: solo se consultan las de la perfumería del usuario.
            verify(credencialesRepository, never()).findByPerfumeriaId(PERFUMERIA_B);
        }
    }

    @Nested
    class GuardarPorPrimeraVez {

        @BeforeEach
        void sinCredenciales() {
            when(credencialesRepository.findByPerfumeriaId(PERFUMERIA_A)).thenReturn(Optional.empty());
        }

        @Test
        void guardaElTokenYElSecretoCifradosEnLaPerfumeriaDelUsuario() {
            when(perfumeriaRepository.getReferenceById(PERFUMERIA_A)).thenReturn(perfumeria(PERFUMERIA_A));
            when(credencialesRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            CredencialesMercadoPagoResponseDTO respuesta =
                    service.guardar(request(TOKEN, SECRETO, ModoMercadoPago.PRUEBA, true), PERFUMERIA_A);

            CredencialesMercadoPago guardadas = capturarGuardadas();
            assertThat(guardadas.getPerfumeria().getId()).isEqualTo(PERFUMERIA_A);
            assertThat(guardadas.getAccessTokenCifrado()).isNotEqualTo(TOKEN).doesNotContain("APP_USR");
            assertThat(cifrador.descifrar(guardadas.getAccessTokenCifrado())).isEqualTo(TOKEN);
            assertThat(cifrador.descifrar(guardadas.getWebhookSecretCifrado())).isEqualTo(SECRETO);
            assertThat(respuesta).isEqualTo(new CredencialesMercadoPagoResponseDTO(true, ModoMercadoPago.PRUEBA, true));
        }

        @Test
        void recortaLosEspaciosCopiadosConElToken() {
            when(perfumeriaRepository.getReferenceById(PERFUMERIA_A)).thenReturn(perfumeria(PERFUMERIA_A));
            when(credencialesRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            service.guardar(request("  " + TOKEN + "\n", " " + SECRETO + " ", ModoMercadoPago.PRUEBA, false), PERFUMERIA_A);

            CredencialesMercadoPago guardadas = capturarGuardadas();
            assertThat(cifrador.descifrar(guardadas.getAccessTokenCifrado())).isEqualTo(TOKEN);
            assertThat(cifrador.descifrar(guardadas.getWebhookSecretCifrado())).isEqualTo(SECRETO);
        }

        @Test
        void sinAccessTokenResponde400EnEseCampo() {
            when(perfumeriaRepository.getReferenceById(PERFUMERIA_A)).thenReturn(perfumeria(PERFUMERIA_A));

            assertThatThrownBy(() -> service.guardar(request("  ", SECRETO, ModoMercadoPago.PRUEBA, true), PERFUMERIA_A))
                    .isInstanceOf(DatosInvalidosException.class)
                    .hasFieldOrPropertyWithValue("campo", "accessToken");
            verify(credencialesRepository, never()).save(any());
        }

        @Test
        void sinSecretoDelWebhookResponde400EnEseCampo() {
            when(perfumeriaRepository.getReferenceById(PERFUMERIA_A)).thenReturn(perfumeria(PERFUMERIA_A));

            assertThatThrownBy(() -> service.guardar(request(TOKEN, null, ModoMercadoPago.PRUEBA, true), PERFUMERIA_A))
                    .isInstanceOf(DatosInvalidosException.class)
                    .hasFieldOrPropertyWithValue("campo", "webhookSecret");
            verify(credencialesRepository, never()).save(any());
        }
    }

    @Nested
    class Actualizar {

        private CredencialesMercadoPago guardadas;
        private String tokenCifradoAntes;
        private String secretoCifradoAntes;

        @BeforeEach
        void conCredencialesGuardadas() {
            guardadas = guardadas(PERFUMERIA_A, ModoMercadoPago.PRUEBA, false);
            tokenCifradoAntes = guardadas.getAccessTokenCifrado();
            secretoCifradoAntes = guardadas.getWebhookSecretCifrado();
            when(credencialesRepository.findByPerfumeriaId(PERFUMERIA_A)).thenReturn(Optional.of(guardadas));
            when(credencialesRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        }

        @Test
        void conTokenYSecretoVaciosConservaLosGuardadosYCambiaModoYActivo() {
            CredencialesMercadoPagoResponseDTO respuesta =
                    service.guardar(request("", null, ModoMercadoPago.PRODUCCION, true), PERFUMERIA_A);

            assertThat(guardadas.getAccessTokenCifrado()).isEqualTo(tokenCifradoAntes);
            assertThat(guardadas.getWebhookSecretCifrado()).isEqualTo(secretoCifradoAntes);
            assertThat(respuesta).isEqualTo(new CredencialesMercadoPagoResponseDTO(true, ModoMercadoPago.PRODUCCION, true));
            // Actualiza la fila existente: no crea otra (hay una sola por perfumería).
            verify(perfumeriaRepository, never()).getReferenceById(any());
        }

        @Test
        void conUnTokenNuevoReemplazaSoloElToken() {
            service.guardar(request("APP_USR-token-nuevo", "", ModoMercadoPago.PRUEBA, false), PERFUMERIA_A);

            assertThat(cifrador.descifrar(guardadas.getAccessTokenCifrado())).isEqualTo("APP_USR-token-nuevo");
            assertThat(guardadas.getWebhookSecretCifrado()).isEqualTo(secretoCifradoAntes);
        }

        @Test
        void puedeDesactivarLosPagos() {
            guardadas.setActivo(true);

            CredencialesMercadoPagoResponseDTO respuesta =
                    service.guardar(request(null, null, ModoMercadoPago.PRUEBA, false), PERFUMERIA_A);

            assertThat(respuesta.activo()).isFalse();
            assertThat(guardadas.isActivo()).isFalse();
        }
    }

    @Nested
    class ParaCobrarConMercadoPago {

        @Test
        void conCredencialesActivasDevuelveElTokenDescifrado() {
            when(credencialesRepository.findByPerfumeriaId(PERFUMERIA_A))
                    .thenReturn(Optional.of(guardadas(PERFUMERIA_A, ModoMercadoPago.PRUEBA, true)));

            assertThat(service.paraCobrar(PERFUMERIA_A))
                    .hasValueSatisfying(credenciales -> assertThat(credenciales.accessToken()).isEqualTo(TOKEN));
        }

        @Test
        void conCredencialesInactivasNoDevuelveNada() {
            when(credencialesRepository.findByPerfumeriaId(PERFUMERIA_A))
                    .thenReturn(Optional.of(guardadas(PERFUMERIA_A, ModoMercadoPago.PRUEBA, false)));

            assertThat(service.paraCobrar(PERFUMERIA_A)).isEmpty();
        }

        @Test
        void sinCredencialesNoDevuelveNadaYNoMiraLasDeOtraPerfumeria() {
            when(credencialesRepository.findByPerfumeriaId(PERFUMERIA_B)).thenReturn(Optional.empty());

            assertThat(service.paraCobrar(PERFUMERIA_B)).isEmpty();
            verify(credencialesRepository, never()).findByPerfumeriaId(PERFUMERIA_A);
        }

        @Test
        void elTokenNoApareceAlConvertirloEnTexto() {
            // Un log.info("{}", credenciales) o un mensaje de error no tiene que mostrar el token.
            assertThat(new CredencialesMercadoPagoService.ParaCobrar(TOKEN).toString())
                    .doesNotContain(TOKEN)
                    .contains("***");
        }
    }

    @Nested
    class ParaElWebhook {

        @Test
        void devuelveElTokenYElSecretoDescifradosAunqueLosPagosEstenDesactivados() {
            // Un reembolso o un aprobado tardío pueden avisar después de que el admin apagó los pagos.
            when(credencialesRepository.findByPerfumeriaId(PERFUMERIA_A))
                    .thenReturn(Optional.of(guardadas(PERFUMERIA_A, ModoMercadoPago.PRUEBA, false)));

            assertThat(service.paraWebhook(PERFUMERIA_A)).hasValueSatisfying(credenciales -> {
                assertThat(credenciales.accessToken()).isEqualTo(TOKEN);
                assertThat(credenciales.webhookSecret()).isEqualTo(SECRETO);
            });
        }

        @Test
        void sinCredencialesNoDevuelveNada() {
            when(credencialesRepository.findByPerfumeriaId(PERFUMERIA_B)).thenReturn(Optional.empty());

            assertThat(service.paraWebhook(PERFUMERIA_B)).isEmpty();
        }

        @Test
        void niElTokenNiElSecretoAparecenAlConvertirloEnTexto() {
            String texto = new CredencialesMercadoPagoService.ParaWebhook(TOKEN, SECRETO).toString();

            assertThat(texto).doesNotContain(TOKEN).doesNotContain(SECRETO);
        }
    }

    @Nested
    class PagosHabilitados {

        @Test
        void consultaSoloLasCredencialesActivasDeEsaPerfumeria() {
            when(credencialesRepository.existsByPerfumeriaIdAndActivoTrue(PERFUMERIA_A)).thenReturn(true);

            assertThat(service.pagosHabilitados(PERFUMERIA_A)).isTrue();
            assertThat(service.pagosHabilitados(PERFUMERIA_B)).isFalse();
        }
    }

    private CredencialesMercadoPago capturarGuardadas() {
        ArgumentCaptor<CredencialesMercadoPago> captor = ArgumentCaptor.forClass(CredencialesMercadoPago.class);
        verify(credencialesRepository).save(captor.capture());
        return captor.getValue();
    }

    private CredencialesMercadoPago guardadas(Long perfumeriaId, ModoMercadoPago modo, boolean activo) {
        CredencialesMercadoPago credenciales = new CredencialesMercadoPago();
        ReflectionTestUtils.setField(credenciales, "id", 50L);
        credenciales.setPerfumeria(perfumeria(perfumeriaId));
        credenciales.setAccessTokenCifrado(cifrador.cifrar(TOKEN));
        credenciales.setWebhookSecretCifrado(cifrador.cifrar(SECRETO));
        credenciales.setModo(modo);
        credenciales.setActivo(activo);
        return credenciales;
    }

    private static CredencialesMercadoPagoRequestDTO request(String token, String secreto, ModoMercadoPago modo,
                                                             boolean activo) {
        return new CredencialesMercadoPagoRequestDTO(token, secreto, modo, activo);
    }

    private static Perfumeria perfumeria(Long id) {
        Perfumeria perfumeria = new Perfumeria();
        ReflectionTestUtils.setField(perfumeria, "id", id);
        return perfumeria;
    }
}
