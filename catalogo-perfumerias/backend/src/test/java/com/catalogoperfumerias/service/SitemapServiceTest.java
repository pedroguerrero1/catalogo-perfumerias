package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.SitemapPerfumeriaDTO;
import com.catalogoperfumerias.dto.SitemapProductoDTO;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.repository.CategoriaRepository;
import com.catalogoperfumerias.repository.CategoriaRepository.CategoriaParaSitemap;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.repository.ProductoRepository;
import com.catalogoperfumerias.repository.ProductoRepository.ProductoParaSitemap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios de SitemapService: cómo agrupa por perfumería. Qué entra (activos, perfumerías activas,
 * categorías con productos) se prueba contra MySQL en CatalogoPublicoRepositoryTest.
 */
@ExtendWith(MockitoExtension.class)
class SitemapServiceTest {

    private static final Long LUMIERE = 1L;
    private static final Long AMBAR = 2L;

    @Mock
    private PerfumeriaRepository perfumeriaRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private ProductoRepository productoRepository;

    private SitemapService sitemapService;

    @BeforeEach
    void crearService() {
        sitemapService = new SitemapService(perfumeriaRepository, categoriaRepository, productoRepository);
    }

    @Test
    void cadaCategoriaYProductoVaConSuPerfumeria() {
        when(perfumeriaRepository.findByActivaTrueOrderBySlugAsc())
                .thenReturn(List.of(perfumeria(AMBAR, "ambar"), perfumeria(LUMIERE, "lumiere")));
        when(categoriaRepository.buscarParaSitemap()).thenReturn(List.of(
                categoria(LUMIERE, "decants"), categoria(AMBAR, "perfumes"), categoria(LUMIERE, "perfumes")));
        when(productoRepository.buscarParaSitemap()).thenReturn(List.of(
                producto(AMBAR, "dior-sauvage-edp-100ml", LocalDateTime.of(2026, 12, 1, 23, 59)),
                producto(LUMIERE, "dior-sauvage-edp-100ml", LocalDateTime.of(2026, 12, 10, 9, 30))));

        assertThat(sitemapService.obtener()).containsExactly(
                new SitemapPerfumeriaDTO("ambar", List.of("perfumes"),
                        List.of(new SitemapProductoDTO("dior-sauvage-edp-100ml", LocalDate.of(2026, 12, 1)))),
                new SitemapPerfumeriaDTO("lumiere", List.of("decants", "perfumes"),
                        List.of(new SitemapProductoDTO("dior-sauvage-edp-100ml", LocalDate.of(2026, 12, 10)))));
    }

    @Test
    void unaPerfumeriaSinProductosVaIgualConSuInicio() {
        when(perfumeriaRepository.findByActivaTrueOrderBySlugAsc()).thenReturn(List.of(perfumeria(LUMIERE, "lumiere")));
        when(categoriaRepository.buscarParaSitemap()).thenReturn(List.of());
        when(productoRepository.buscarParaSitemap()).thenReturn(List.of());

        assertThat(sitemapService.obtener())
                .containsExactly(new SitemapPerfumeriaDTO("lumiere", List.of(), List.of()));
    }

    private static Perfumeria perfumeria(Long id, String slug) {
        Perfumeria perfumeria = new Perfumeria();
        ReflectionTestUtils.setField(perfumeria, "id", id);
        perfumeria.setSlug(slug);
        return perfumeria;
    }

    private static CategoriaParaSitemap categoria(Long perfumeriaId, String slug) {
        return new CategoriaParaSitemap() {
            public Long getPerfumeriaId() {
                return perfumeriaId;
            }

            public String getSlug() {
                return slug;
            }
        };
    }

    private static ProductoParaSitemap producto(Long perfumeriaId, String slug, LocalDateTime actualizadoEn) {
        return new ProductoParaSitemap() {
            public Long getPerfumeriaId() {
                return perfumeriaId;
            }

            public String getSlug() {
                return slug;
            }

            public LocalDateTime getActualizadoEn() {
                return actualizadoEn;
            }
        };
    }
}
