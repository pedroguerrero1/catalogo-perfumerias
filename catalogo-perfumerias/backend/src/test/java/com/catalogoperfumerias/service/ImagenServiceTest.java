package com.catalogoperfumerias.service;

import com.catalogoperfumerias.exception.ImagenInvalidaException;
import com.catalogoperfumerias.exception.ServicioImagenesException;
import com.catalogoperfumerias.service.ImagenService.ImagenSubida;
import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Cloudinary es un mock: estos tests no suben nada ni necesitan credenciales.
 * Se prueba lo que es nuestro: qué archivos se aceptan, qué se le pide a Cloudinary y qué pasa si falla.
 */
@ExtendWith(MockitoExtension.class)
class ImagenServiceTest {

    private static final Long PERFUMERIA_ID = 7L;

    // Solo los primeros bytes de cada formato, más relleno: es lo único que mira la validación.
    private static final byte[] JPG = conRelleno(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0});
    private static final byte[] PNG = conRelleno(new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
    private static final byte[] WEBP = conRelleno("RIFF\0\0\0\0WEBPVP8 ".getBytes(StandardCharsets.US_ASCII));

    @Mock
    private Cloudinary cloudinary;

    @Mock
    private Uploader uploader;

    private ImagenService imagenService;

    @BeforeEach
    void setUp() {
        imagenService = new ImagenService(cloudinary);
    }

    @Nested
    class Subir {

        @Test
        void subeALaCarpetaDeLaPerfumeriaYDevuelveLaUrlYElId() throws IOException {
            given(cloudinary.uploader()).willReturn(uploader);
            given(uploader.upload(any(), anyMap())).willReturn(Map.of(
                    "secure_url", "https://res.cloudinary.com/nube/image/upload/v1/perfumerias/7/productos/abc.jpg",
                    "public_id", "perfumerias/7/productos/abc"));

            ImagenSubida subida = imagenService.subir(archivo("sauvage.jpg", "image/jpeg", JPG), PERFUMERIA_ID,
                    "productos");

            assertThat(subida.url())
                    .isEqualTo("https://res.cloudinary.com/nube/image/upload/v1/perfumerias/7/productos/abc.jpg");
            assertThat(subida.id()).isEqualTo("perfumerias/7/productos/abc");

            @SuppressWarnings("unchecked")
            ArgumentCaptor<Map<String, Object>> opciones = ArgumentCaptor.forClass(Map.class);
            verify(uploader).upload(eq(JPG), opciones.capture());
            assertThat(opciones.getValue())
                    .containsEntry("folder", "perfumerias/7/productos")
                    .containsEntry("resource_type", "image")
                    .containsEntry("allowed_formats", "jpg,png,webp");
        }

        @ParameterizedTest
        @MethodSource("com.catalogoperfumerias.service.ImagenServiceTest#formatosPermitidos")
        void aceptaJpgPngYWebp(byte[] contenido) throws IOException {
            given(cloudinary.uploader()).willReturn(uploader);
            given(uploader.upload(any(), anyMap())).willReturn(Map.of("secure_url", "https://x", "public_id", "x"));

            assertThatCode(() -> imagenService.subir(archivo("foto", "image/*", contenido), PERFUMERIA_ID, "productos"))
                    .doesNotThrowAnyException();
        }

        @Test
        void rechazaUnArchivoQueDiceSerJpgPeroNoLoEsSinSubirlo() {
            // El Content-Type y la extensión los elige quien sube el archivo: no se les cree.
            MockMultipartFile pdf = archivo("sauvage.jpg", "image/jpeg",
                    conRelleno("%PDF-1.7".getBytes(StandardCharsets.US_ASCII)));

            assertThatThrownBy(() -> imagenService.subir(pdf, PERFUMERIA_ID, "productos"))
                    .isInstanceOf(ImagenInvalidaException.class)
                    .hasMessage(ImagenService.FORMATO_INVALIDO);
            verifyNoInteractions(cloudinary);
        }

        @Test
        void rechazaUnGifAunqueSeaUnaImagen() {
            MockMultipartFile gif = archivo("animado.gif", "image/gif",
                    conRelleno("GIF89a".getBytes(StandardCharsets.US_ASCII)));

            assertThatThrownBy(() -> imagenService.subir(gif, PERFUMERIA_ID, "productos"))
                    .isInstanceOf(ImagenInvalidaException.class)
                    .hasMessage(ImagenService.FORMATO_INVALIDO);
            verifyNoInteractions(cloudinary);
        }

        @Test
        void rechazaUnArchivoVacioOAusente() {
            assertThatThrownBy(() -> imagenService.subir(archivo("vacio.jpg", "image/jpeg", new byte[0]),
                    PERFUMERIA_ID, "productos"))
                    .isInstanceOf(ImagenInvalidaException.class)
                    .hasMessage(ImagenService.ARCHIVO_VACIO);
            assertThatThrownBy(() -> imagenService.subir(null, PERFUMERIA_ID, "productos"))
                    .isInstanceOf(ImagenInvalidaException.class)
                    .hasMessage(ImagenService.ARCHIVO_VACIO);
            verifyNoInteractions(cloudinary);
        }

        @Test
        void unRiffQueNoEsWebpSeRechaza() {
            // RIFF también es el contenedor de WAV y AVI: hace falta la marca WEBP en el byte 8.
            MockMultipartFile wav = archivo("audio.webp", "image/webp",
                    conRelleno("RIFF\0\0\0\0WAVEfmt ".getBytes(StandardCharsets.US_ASCII)));

            assertThatThrownBy(() -> imagenService.subir(wav, PERFUMERIA_ID, "productos"))
                    .isInstanceOf(ImagenInvalidaException.class);
        }

        @Test
        void sinConexionConCloudinaryLanzaServicioImagenes() throws IOException {
            given(cloudinary.uploader()).willReturn(uploader);
            given(uploader.upload(any(), anyMap())).willThrow(new IOException("Connection refused"));

            assertThatThrownBy(() -> imagenService.subir(archivo("a.jpg", "image/jpeg", JPG), PERFUMERIA_ID,
                    "productos"))
                    .isInstanceOf(ServicioImagenesException.class)
                    .hasCauseInstanceOf(IOException.class);
        }

        @Test
        void unErrorDeCloudinaryComoCredencialesInvalidasLanzaServicioImagenes() throws IOException {
            given(cloudinary.uploader()).willReturn(uploader);
            given(uploader.upload(any(), anyMap())).willThrow(new RuntimeException("Invalid Signature"));

            assertThatThrownBy(() -> imagenService.subir(archivo("a.jpg", "image/jpeg", JPG), PERFUMERIA_ID,
                    "productos"))
                    .isInstanceOf(ServicioImagenesException.class);
        }
    }

    @Nested
    class Borrar {

        @Test
        void pideACloudinaryBorrarlaEInvalidarLaCache() throws IOException {
            given(cloudinary.uploader()).willReturn(uploader);
            given(uploader.destroy(anyString(), anyMap())).willReturn(Map.of("result", "ok"));

            imagenService.borrar("perfumerias/7/productos/abc");

            verify(uploader).destroy("perfumerias/7/productos/abc",
                    Map.of("resource_type", "image", "invalidate", true));
        }

        @Test
        void sinImagenNoLlamaACloudinary() {
            imagenService.borrar(null);

            verifyNoInteractions(cloudinary);
        }

        @Test
        void siCloudinaryFallaNoCortaLaOperacion() throws IOException {
            // La imagen ya se cambió en la base: una huérfana en Cloudinary es mejor que un error para el admin.
            given(cloudinary.uploader()).willReturn(uploader);
            given(uploader.destroy(anyString(), anyMap())).willThrow(new IOException("Connection refused"));

            assertThatCode(() -> imagenService.borrar("perfumerias/7/productos/abc")).doesNotThrowAnyException();
        }

        @Test
        void siLaImagenYaNoExisteNoCortaLaOperacion() throws IOException {
            given(cloudinary.uploader()).willReturn(uploader);
            given(uploader.destroy(anyString(), anyMap())).willReturn(Map.of("result", "not found"));

            assertThatCode(() -> imagenService.borrar("perfumerias/7/productos/abc")).doesNotThrowAnyException();
        }
    }

    static Stream<byte[]> formatosPermitidos() {
        return Stream.of(JPG, PNG, WEBP);
    }

    private static MockMultipartFile archivo(String nombre, String tipo, byte[] contenido) {
        return new MockMultipartFile("archivo", nombre, tipo, contenido);
    }

    private static byte[] conRelleno(byte[] inicio) {
        byte[] contenido = new byte[64];
        System.arraycopy(inicio, 0, contenido, 0, inicio.length);
        return contenido;
    }
}
