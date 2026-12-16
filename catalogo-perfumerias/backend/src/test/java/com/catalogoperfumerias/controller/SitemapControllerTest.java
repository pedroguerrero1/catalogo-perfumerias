package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.SitemapPerfumeriaDTO;
import com.catalogoperfumerias.dto.SitemapProductoDTO;
import com.catalogoperfumerias.security.SeguridadDePrueba;
import com.catalogoperfumerias.service.SitemapService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Datos del sitemap: sin login y con la fecha como día (yyyy-MM-dd). */
@WebMvcTest(SitemapController.class)
@SeguridadDePrueba
class SitemapControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SitemapService sitemapService;

    @Test
    void sinAutenticarDevuelveLasPerfumeriasConSusCategoriasYProductos() throws Exception {
        given(sitemapService.obtener()).willReturn(List.of(new SitemapPerfumeriaDTO("lumiere", List.of("decants"),
                List.of(new SitemapProductoDTO("dior-sauvage-edp-100ml", LocalDate.of(2026, 12, 10))))));

        mockMvc.perform(get("/api/publico/sitemap"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug").value("lumiere"))
                .andExpect(jsonPath("$[0].categorias[0]").value("decants"))
                .andExpect(jsonPath("$[0].productos[0].slug").value("dior-sauvage-edp-100ml"))
                .andExpect(jsonPath("$[0].productos[0].actualizado").value("2026-12-10"));
    }
}
