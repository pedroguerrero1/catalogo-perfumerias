package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.dto.FiltroCatalogoDTO;
import com.catalogoperfumerias.entity.Categoria;
import com.catalogoperfumerias.entity.Genero;
import com.catalogoperfumerias.entity.Marca;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.entity.Producto;
import com.catalogoperfumerias.entity.TipoProducto;
import com.catalogoperfumerias.repository.CategoriaRepository.CategoriaParaSitemap;
import com.catalogoperfumerias.repository.ProductoRepository.ProductoParaSitemap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Listado público con filtros (D-031) contra MySQL (catalogo_test). Tiene que ser contra MySQL y no una base
 * en memoria: la búsqueda sin mayúsculas ni tildes depende de la collation utf8mb4_0900_ai_ci (D-015).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class CatalogoPublicoRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private MarcaRepository marcaRepository;

    @Autowired
    private PerfumeriaRepository perfumeriaRepository;

    private Perfumeria perfumeria;
    private Perfumeria otra;
    private Marca dior;
    private Categoria decants;

    @BeforeEach
    void crearCatalogo() {
        perfumeria = crearPerfumeria("test-catalogo-a");
        dior = crearMarca(perfumeria, "Dior");
        Marca lancome = crearMarca(perfumeria, "Lancôme");
        Categoria perfumes = crearCategoria(perfumeria, "Perfumes", "perfumes");
        decants = crearCategoria(perfumeria, "Decants", "decants");
        TipoProducto edp = crearTipo(perfumeria, "EDP");

        crearProducto(perfumeria, dior, perfumes, edp, "Sauvage", Genero.HOMBRE, "150000.00", true);
        crearProducto(perfumeria, lancome, perfumes, edp, "La Vie Est Belle", Genero.MUJER, "120000.00", true);
        crearProducto(perfumeria, lancome, decants, edp, "Idôle", Genero.MUJER, "20000.00", true);
        crearProducto(perfumeria, dior, decants, edp, "Vainilla 100%", Genero.UNISEX, "15000.00", true);
        // Inactivo: está en la base, pero el catálogo público no lo muestra (D-009).
        crearProducto(perfumeria, dior, perfumes, edp, "J'adore", Genero.MUJER, "140000.00", false);
        // Una categoría y una marca que solo tienen un producto inactivo, y una categoría sin productos:
        // no van en el menú ni en los filtros.
        Categoria bodySplash = crearCategoria(perfumeria, "Body Splash", "body-splash");
        crearCategoria(perfumeria, "Sin productos", "sin-productos");
        crearProducto(perfumeria, crearMarca(perfumeria, "Chanel"), bodySplash, edp,
                "Coco Splash", Genero.MUJER, "9000.00", false);

        // Otra perfumería con un producto igual: nunca tiene que aparecer en el catálogo de la primera.
        otra = crearPerfumeria("test-catalogo-b");
        TipoProducto edpDeOtra = crearTipo(otra, "EDP");
        Categoria perfumesDeOtra = crearCategoria(otra, "Perfumes", "perfumes");
        crearProducto(otra, crearMarca(otra, "Dior"), perfumesDeOtra, edpDeOtra,
                "Sauvage", Genero.HOMBRE, "150000.00", true);
        crearProducto(otra, crearMarca(otra, "Chanel"), perfumesDeOtra, edpDeOtra,
                "Bleu", Genero.HOMBRE, "30000.00", true);

        em.flush();
        em.clear();
    }

    @Test
    void sinFiltrosTraeLosActivosDeLaPerfumeria() {
        assertThat(nombres(FiltroCatalogoDTO.vacio()))
                .containsExactly("Idôle", "La Vie Est Belle", "Sauvage", "Vainilla 100%");
    }

    @Test
    void laBusquedaNoDistingueMayusculas() {
        assertThat(nombres(buscar("SAUVAGE"))).containsExactly("Sauvage");
    }

    @Test
    void laBusquedaAceptaTextoParcial() {
        assertThat(nombres(buscar("sauv"))).containsExactly("Sauvage");
    }

    @Test
    void laBusquedaNoDistingueTildes() {
        assertThat(nombres(buscar("idole"))).containsExactly("Idôle");
    }

    @Test
    void laBusquedaIncluyeElNombreDeLaMarca() {
        // "DIOR" no está en el nombre de ningún producto: los encuentra por la marca.
        assertThat(nombres(buscar("DIOR"))).containsExactly("Sauvage", "Vainilla 100%");
        assertThat(nombres(buscar("lancome"))).containsExactly("Idôle", "La Vie Est Belle");
    }

    @Test
    void losComodinesDelLikeSeBuscanComoTexto() {
        // Sin escaparlo, "%" traería todo el catálogo.
        assertThat(nombres(buscar("%"))).containsExactly("Vainilla 100%");
        assertThat(nombres(buscar("_"))).isEmpty();
    }

    @Test
    void unaBusquedaEnBlancoNoFiltra() {
        assertThat(nombres(buscar("   "))).hasSize(4);
    }

    @Test
    void elInactivoNoApareceNiBuscandoloPorNombre() {
        assertThat(nombres(buscar("adore"))).isEmpty();
    }

    @Test
    void filtraPorMarcaCategoriaYGenero() {
        assertThat(nombres(new FiltroCatalogoDTO(null, dior.getId(), null, null, null, null)))
                .containsExactly("Sauvage", "Vainilla 100%");
        assertThat(nombres(new FiltroCatalogoDTO(null, null, decants.getId(), null, null, null)))
                .containsExactly("Idôle", "Vainilla 100%");
        assertThat(nombres(new FiltroCatalogoDTO(null, null, null, Genero.MUJER, null, null)))
                .containsExactly("Idôle", "La Vie Est Belle");
    }

    @Test
    void elRangoDePrecioIncluyeLosExtremos() {
        FiltroCatalogoDTO filtro = new FiltroCatalogoDTO(null, null, null, null,
                new BigDecimal("20000"), new BigDecimal("120000"));

        assertThat(nombres(filtro)).containsExactly("Idôle", "La Vie Est Belle");
    }

    @Test
    void losFiltrosSeCombinan() {
        FiltroCatalogoDTO filtro = new FiltroCatalogoDTO("vainilla", dior.getId(), decants.getId(),
                Genero.UNISEX, null, new BigDecimal("15000"));

        assertThat(nombres(filtro)).containsExactly("Vainilla 100%");
    }

    @Test
    void paginaYCuentaSoloLoQueCumpleLosFiltros() {
        Page<Producto> pagina = productoRepository.findAll(
                ProductoSpecifications.catalogoPublico(perfumeria.getId(), FiltroCatalogoDTO.vacio()),
                PageRequest.of(1, 3, Sort.by("nombre").and(Sort.by("id"))));

        assertThat(pagina.getTotalElements()).isEqualTo(4);
        assertThat(pagina.getTotalPages()).isEqualTo(2);
        assertThat(pagina.getContent()).extracting(Producto::getNombre).containsExactly("Vainilla 100%");
    }

    @Test
    void elDetalleBuscaElSlugEnLaPerfumeriaYSoloEntreLosActivos() {
        Long id = perfumeria.getId();

        assertThat(productoRepository.findByPerfumeriaIdAndSlugAndActivoTrue(id, slugDe("Sauvage")))
                .map(Producto::getNombre).contains("Sauvage");
        // Mismo slug en las dos perfumerías: cada una encuentra el suyo.
        assertThat(productoRepository.findByPerfumeriaIdAndSlugAndActivoTrue(otra.getId(), slugDe("Sauvage")))
                .map(producto -> producto.getPerfumeria().getId()).contains(otra.getId());
        // Inactivo y de otra perfumería: no se encuentran.
        assertThat(productoRepository.findByPerfumeriaIdAndSlugAndActivoTrue(id, slugDe("J'adore"))).isEmpty();
        assertThat(productoRepository.findByPerfumeriaIdAndSlugAndActivoTrue(id, slugDe("Bleu"))).isEmpty();
    }

    @Test
    void elMenuSoloTraeCategoriasConProductosActivosDeLaPerfumeria() {
        // Sin "Body Splash" (solo inactivos) ni "Sin productos"; tampoco las de la otra perfumería.
        assertThat(categoriaRepository.buscarConProductosActivos(perfumeria.getId()))
                .extracting(Categoria::getNombre)
                .containsExactly("Decants", "Perfumes");
    }

    @Test
    void elFiltroDeMarcaSoloTraeMarcasConProductosActivosDeLaPerfumeria() {
        // Chanel tiene un producto inactivo acá y uno activo en la otra perfumería: no aparece.
        assertThat(marcaRepository.buscarConProductosActivos(perfumeria.getId()))
                .extracting(Marca::getNombre)
                .containsExactly("Dior", "Lancôme");
    }

    /**
     * Listado del panel (tarea 10.5). Usa los mismos datos: la búsqueda es la del catálogo, pero el admin
     * ve también los inactivos para poder volver a activarlos.
     */
    @Nested
    class ListadoDelPanel {

        @Test
        void sinBusquedaTraeTodosLosDeLaPerfumeriaIncluidosLosInactivos() {
            assertThat(nombresDelPanel(null))
                    .containsExactly("Coco Splash", "Idôle", "J'adore", "La Vie Est Belle", "Sauvage", "Vainilla 100%");
        }

        @Test
        void laBusquedaEncuentraInactivosSinDistinguirMayusculasNiTildes() {
            assertThat(nombresDelPanel("ADORE")).containsExactly("J'adore");
            assertThat(nombresDelPanel("idole")).containsExactly("Idôle");
        }

        @Test
        void laBusquedaIncluyeLaMarcaYNuncaTraeProductosDeOtraPerfumeria() {
            // La otra perfumería también tiene Dior Sauvage y Chanel Bleu: no aparecen.
            assertThat(nombresDelPanel("dior")).containsExactly("J'adore", "Sauvage", "Vainilla 100%");
            assertThat(nombresDelPanel("chanel")).containsExactly("Coco Splash");
            assertThat(nombresDelPanel("bleu")).isEmpty();
        }

        @Test
        void unaBusquedaEnBlancoNoFiltra() {
            assertThat(nombresDelPanel("  ")).hasSize(6);
        }

        private List<String> nombresDelPanel(String buscar) {
            return productoRepository.findAll(ProductoSpecifications.panel(perfumeria.getId(), buscar),
                            PageRequest.of(0, 20, Sort.by("nombre").and(Sort.by("id"))))
                    .map(Producto::getNombre)
                    .getContent();
        }
    }

    @Test
    void escaparLikeEscapaLosComodinesYElPropioEscape() {
        assertThat(ProductoSpecifications.escaparLike("50%_off!")).isEqualTo("50!%!_off!!");
    }

    @Nested
    class Sitemap {

        private Perfumeria inactiva;

        // Una perfumería dada de baja con un producto activo: nada suyo va al sitemap.
        @BeforeEach
        void crearPerfumeriaInactiva() {
            inactiva = crearPerfumeria("test-catalogo-inactiva");
            inactiva.setActiva(false);
            Categoria perfumesDeInactiva = crearCategoria(inactiva, "Perfumes", "perfumes");
            crearProducto(inactiva, crearMarca(inactiva, "Dior"), perfumesDeInactiva, crearTipo(inactiva, "EDP"),
                    "Hypnotic Poison", Genero.MUJER, "90000.00", true);
            em.flush();
            em.clear();
        }

        // La base de test puede tener perfumerías de otros tests: se mira solo las de este.
        private boolean esDeEsteTest(Long perfumeriaId) {
            return List.of(perfumeria.getId(), otra.getId(), inactiva.getId()).contains(perfumeriaId);
        }

        @Test
        void soloLasPerfumeriasActivas() {
            assertThat(perfumeriaRepository.findByActivaTrueOrderBySlugAsc())
                    .extracting(Perfumeria::getSlug)
                    .contains("test-catalogo-a", "test-catalogo-b")
                    .doesNotContain("test-catalogo-inactiva");
        }

        @Test
        void categoriasConProductosActivosDeCadaPerfumeria() {
            // Sin "body-splash" (solo inactivos), "sin-productos" ni la de la perfumería inactiva.
            assertThat(categoriaRepository.buscarParaSitemap())
                    .filteredOn(categoria -> esDeEsteTest(categoria.getPerfumeriaId()))
                    .extracting(CategoriaParaSitemap::getPerfumeriaId, CategoriaParaSitemap::getSlug)
                    .containsExactlyInAnyOrder(
                            tuple(perfumeria.getId(), "decants"),
                            tuple(perfumeria.getId(), "perfumes"),
                            tuple(otra.getId(), "perfumes"));
        }

        @Test
        void productosActivosDeCadaPerfumeriaConSuFechaDeActualizacion() {
            List<ProductoParaSitemap> productos = productoRepository.buscarParaSitemap().stream()
                    .filter(producto -> esDeEsteTest(producto.getPerfumeriaId()))
                    .toList();

            // Sin J'adore ni Coco Splash (inactivos) ni Hypnotic Poison (perfumería inactiva).
            assertThat(productos)
                    .extracting(ProductoParaSitemap::getPerfumeriaId, ProductoParaSitemap::getSlug)
                    .containsExactlyInAnyOrder(
                            tuple(perfumeria.getId(), slugDe("Sauvage")),
                            tuple(perfumeria.getId(), slugDe("La Vie Est Belle")),
                            tuple(perfumeria.getId(), slugDe("Idôle")),
                            tuple(perfumeria.getId(), slugDe("Vainilla 100%")),
                            tuple(otra.getId(), slugDe("Sauvage")),
                            tuple(otra.getId(), slugDe("Bleu")));
            assertThat(productos).allSatisfy(producto -> assertThat(producto.getActualizadoEn()).isNotNull());
        }
    }

    private List<String> nombres(FiltroCatalogoDTO filtro) {
        return productoRepository.findAll(
                        ProductoSpecifications.catalogoPublico(perfumeria.getId(), filtro),
                        PageRequest.of(0, 20, Sort.by("nombre").and(Sort.by("id"))))
                .map(Producto::getNombre)
                .getContent();
    }

    private static String slugDe(String nombre) {
        return "p-" + Math.abs(nombre.hashCode());
    }

    private static FiltroCatalogoDTO buscar(String texto) {
        return new FiltroCatalogoDTO(texto, null, null, null, null, null);
    }

    private Perfumeria crearPerfumeria(String slug) {
        Perfumeria nueva = new Perfumeria();
        nueva.setSlug(slug);
        nueva.setNombre("Perfumería " + slug);
        nueva.setActiva(true);
        return em.persist(nueva);
    }

    private Marca crearMarca(Perfumeria duenia, String nombre) {
        Marca marca = new Marca();
        marca.setPerfumeria(duenia);
        marca.setNombre(nombre);
        return em.persist(marca);
    }

    private Categoria crearCategoria(Perfumeria duenia, String nombre, String slug) {
        Categoria categoria = new Categoria();
        categoria.setPerfumeria(duenia);
        categoria.setNombre(nombre);
        categoria.setSlug(slug);
        return em.persist(categoria);
    }

    private TipoProducto crearTipo(Perfumeria duenia, String nombre) {
        TipoProducto tipo = new TipoProducto();
        tipo.setPerfumeria(duenia);
        tipo.setNombre(nombre);
        return em.persist(tipo);
    }

    private void crearProducto(Perfumeria duenia, Marca marca, Categoria categoria, TipoProducto tipo,
                               String nombre, Genero genero, String precio, boolean activo) {
        Producto producto = new Producto();
        producto.setPerfumeria(duenia);
        producto.setMarca(marca);
        producto.setCategoria(categoria);
        producto.setTipoProducto(tipo);
        producto.setNombre(nombre);
        // Slug simple y único dentro del test; el real lo arma GeneradorSlug (D-014).
        producto.setSlug(slugDe(nombre));
        producto.setGenero(genero);
        producto.setMililitros(100);
        producto.setPrecio(new BigDecimal(precio));
        producto.setStock(3);
        producto.setActivo(activo);
        em.persist(producto);
    }
}
