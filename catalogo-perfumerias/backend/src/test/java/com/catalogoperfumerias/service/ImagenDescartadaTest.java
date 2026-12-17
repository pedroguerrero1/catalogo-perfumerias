package com.catalogoperfumerias.service;

import com.catalogoperfumerias.service.ImagenService.ImagenDescartada;
import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * El borrado en Cloudinary depende de cómo termina la transacción, y eso solo se prueba con Spring de verdad:
 * un test unitario no tiene transacción. Cloudinary es un mock; el resto (eventos, transacciones) es real.
 */
@SpringBootTest
@ActiveProfiles("test")
class ImagenDescartadaTest {

    private static final String IMAGEN = "perfumerias/1/productos/vieja";

    @MockitoBean
    private Cloudinary cloudinary;

    @Autowired
    private ApplicationEventPublisher eventos;

    @Autowired
    private TransactionTemplate transaccion;

    private final Uploader uploader = mock(Uploader.class);

    @BeforeEach
    void setUp() throws IOException {
        given(cloudinary.uploader()).willReturn(uploader);
        given(uploader.destroy(anyString(), anyMap())).willReturn(Map.of("result", "ok"));
    }

    @Test
    void conCommitLaImagenSeBorraDeCloudinary() throws IOException {
        transaccion.executeWithoutResult(estado -> eventos.publishEvent(new ImagenDescartada(IMAGEN)));

        verify(uploader).destroy(eq(IMAGEN), any());
    }

    @Test
    void conRollbackLaImagenNoSeBorraPorqueLaBaseLaSigueUsando() {
        transaccion.executeWithoutResult(estado -> {
            eventos.publishEvent(new ImagenDescartada(IMAGEN));
            estado.setRollbackOnly();
        });

        verifyNoInteractions(uploader);
    }

    @Test
    void mientrasLaTransaccionSigueAbiertaNoSeBorraNada() {
        transaccion.executeWithoutResult(estado -> {
            eventos.publishEvent(new ImagenDescartada(IMAGEN));
            verifyNoInteractions(uploader);
        });
    }
}
