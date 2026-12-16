package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.dto.FiltroCatalogoDTO;
import com.catalogoperfumerias.entity.Categoria;
import com.catalogoperfumerias.entity.Genero;
import com.catalogoperfumerias.entity.Marca;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.entity.Producto;
import com.catalogoperfumerias.entity.TipoProducto;
import org.junit.jupiter.api.BeforeEach;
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
    void escaparLikeEscapaLosComodinesYElPropioEscape() {
        assertThat(ProductoSpecifications.escaparLike("50%_off!")).isEqualTo("50!%!_off!!");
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
