package com.catalogoperfumerias.config;

import com.cloudinary.Cloudinary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CloudinaryConfigTest {

    private final CloudinaryConfig config = new CloudinaryConfig();

    @Test
    void conUnaUrlValidaArmaElClienteConHttps() {
        Cloudinary cloudinary = config.cloudinary("cloudinary://123456:secreto@mi-nube");

        assertThat(cloudinary.config.cloudName).isEqualTo("mi-nube");
        assertThat(cloudinary.config.apiKey).isEqualTo("123456");
        assertThat(cloudinary.config.secure).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "https://api.cloudinary.com", "cloudinary://sin-nube"})
    void conUnaUrlMalFormadaNoArrancaYNoMuestraLaUrl(String url) {
        assertThatThrownBy(() -> config.cloudinary(url))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CLOUDINARY_URL")
                .satisfies(ex -> {
                    if (!url.isEmpty()) {
                        assertThat(ex.getMessage()).doesNotContain(url);
                    }
                });
    }
}
