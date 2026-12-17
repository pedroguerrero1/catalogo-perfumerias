package com.catalogoperfumerias.repository;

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
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica que las consultas de los repositorios nunca devuelvan datos de otra perfumería.
 * Corre contra MySQL (catalogo_test) con el esquema de Flyway, no contra una base en memoria:
 * así se prueban las mismas tablas y restricciones que en producción.
 * Cada test corre en una transacción que se deshace al final: la base queda como estaba.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class FiltradoPorPerfumeriaRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private MarcaRepository marcaRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private TipoProductoRepository tipoProductoRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private PerfumeriaRepository perfumeriaRepository;

    private Perfumeria perfumeriaA;
    private Perfumeria perfumeriaB;
    private Marca marcaA;
    private Marca marcaB;
    private Categoria categoriaA;
    private Categoria categoriaB;
    private TipoProducto tipoA;
    private TipoProducto tipoB;
    private Producto productoA;
    private Producto productoB;

    @BeforeEach
    void crearDosPerfumerias() {
        perfumeriaA = crearPerfumeria("test-perfumeria-a", true);
        perfumeriaB = crearPerfumeria("test-perfumeria-b", true);

        // Mismos nombres y slugs en las dos: las restricciones UNIQUE son por perfumería,
        // y las consultas tienen que distinguirlas igual.
        marcaA = crearMarca(perfumeriaA, "Dior");
        marcaB = crearMarca(perfumeriaB, "Dior");
        categoriaA = crearCategoria(perfumeriaA, "Perfumes", "perfumes");
        categoriaB = crearCategoria(perfumeriaB, "Perfumes", "perfumes");
        tipoA = crearTipo(perfumeriaA, "EDP");
        tipoB = crearTipo(perfumeriaB, "EDP");
        productoA = crearProducto(perfumeriaA, marcaA, categoriaA, tipoA);
        productoB = crearProducto(perfumeriaB, marcaB, categoriaB, tipoB);

        // Fuerza los INSERT y vacía la caché de Hibernate: las búsquedas van a la base,
        // no a los objetos que ya están en memoria.
        em.flush();
        em.clear();
    }

    @Test
    void marcaDeOtraPerfumeriaNoSeEncuentra() {
        assertThat(marcaRepository.findByIdAndPerfumeriaId(marcaA.getId(), perfumeriaA.getId())).isPresent();
        assertThat(marcaRepository.findByIdAndPerfumeriaId(marcaB.getId(), perfumeriaA.getId())).isEmpty();
    }

    @Test
    void listadoDeMarcasSoloTraeLasDeLaPerfumeria() {
        List<Marca> marcas = marcaRepository.findByPerfumeriaIdOrderByNombreAsc(perfumeriaA.getId());

        assertThat(marcas).extracting(Marca::getId).containsExactly(marcaA.getId());
    }

    @Test
    void categoriaDeOtraPerfumeriaNoSeEncuentra() {
        assertThat(categoriaRepository.findByIdAndPerfumeriaId(categoriaB.getId(), perfumeriaA.getId())).isEmpty();
        assertThat(categoriaRepository.findByPerfumeriaIdOrderByNombreAsc(perfumeriaA.getId()))
                .extracting(Categoria::getId)
                .containsExactly(categoriaA.getId());
    }

    @Test
    void mismoSlugDeCategoriaDevuelveLaDeCadaPerfumeria() {
        Optional<Categoria> deA = categoriaRepository.findByPerfumeriaIdAndSlug(perfumeriaA.getId(), "perfumes");
        Optional<Categoria> deB = categoriaRepository.findByPerfumeriaIdAndSlug(perfumeriaB.getId(), "perfumes");

        assertThat(deA).map(Categoria::getId).contains(categoriaA.getId());
        assertThat(deB).map(Categoria::getId).contains(categoriaB.getId());
    }

    @Test
    void tipoDeOtraPerfumeriaNoSeEncuentra() {
        assertThat(tipoProductoRepository.findByIdAndPerfumeriaId(tipoB.getId(), perfumeriaA.getId())).isEmpty();
        assertThat(tipoProductoRepository.findByPerfumeriaIdOrderByNombreAsc(perfumeriaA.getId()))
                .extracting(TipoProducto::getId)
                .containsExactly(tipoA.getId());
    }

    @Test
    void productoDeOtraPerfumeriaNoSeEncuentra() {
        assertThat(productoRepository.findByIdAndPerfumeriaId(productoA.getId(), perfumeriaA.getId())).isPresent();
        assertThat(productoRepository.findByIdAndPerfumeriaId(productoB.getId(), perfumeriaA.getId())).isEmpty();
    }

    @Test
    void productosDeUnPedidoSoloSonLosActivosDeLaPerfumeria() {
        Producto ocultoA = crearProducto(perfumeriaA, marcaA, categoriaA, tipoA, "sauvage-oculto", false);
        em.flush();

        // El carrito manda ids de la perfumería A, de la B y uno oculto: solo vuelve el activo de A.
        List<Producto> productos = productoRepository.findByIdInAndPerfumeriaIdAndActivoTrue(
                List.of(productoA.getId(), productoB.getId(), ocultoA.getId()), perfumeriaA.getId());

        assertThat(productos).extracting(Producto::getId).containsExactly(productoA.getId());
    }

    @Test
    void listadoDeProductosSoloTraeLosDeLaPerfumeria() {
        Page<Producto> pagina = productoRepository.findAll(
                ProductoSpecifications.panel(perfumeriaA.getId(), null), PageRequest.of(0, 20));

        assertThat(pagina.getTotalElements()).isEqualTo(1);
        assertThat(pagina.getContent()).extracting(Producto::getId).containsExactly(productoA.getId());
    }

    @Test
    void perfumeriaInactivaNoSeEncuentraPorSlug() {
        crearPerfumeria("test-perfumeria-inactiva", false);
        em.flush();

        assertThat(perfumeriaRepository.findBySlugAndActivaTrue("test-perfumeria-a")).isPresent();
        assertThat(perfumeriaRepository.findBySlugAndActivaTrue("test-perfumeria-inactiva")).isEmpty();
    }

    private Perfumeria crearPerfumeria(String slug, boolean activa) {
        Perfumeria perfumeria = new Perfumeria();
        perfumeria.setSlug(slug);
        perfumeria.setNombre("Perfumería " + slug);
        perfumeria.setActiva(activa);
        return em.persist(perfumeria);
    }

    private Marca crearMarca(Perfumeria perfumeria, String nombre) {
        Marca marca = new Marca();
        marca.setPerfumeria(perfumeria);
        marca.setNombre(nombre);
        return em.persist(marca);
    }

    private Categoria crearCategoria(Perfumeria perfumeria, String nombre, String slug) {
        Categoria categoria = new Categoria();
        categoria.setPerfumeria(perfumeria);
        categoria.setNombre(nombre);
        categoria.setSlug(slug);
        return em.persist(categoria);
    }

    private TipoProducto crearTipo(Perfumeria perfumeria, String nombre) {
        TipoProducto tipo = new TipoProducto();
        tipo.setPerfumeria(perfumeria);
        tipo.setNombre(nombre);
        return em.persist(tipo);
    }

    private Producto crearProducto(Perfumeria perfumeria, Marca marca, Categoria categoria, TipoProducto tipo) {
        return crearProducto(perfumeria, marca, categoria, tipo, "sauvage-100ml", true);
    }

    private Producto crearProducto(Perfumeria perfumeria, Marca marca, Categoria categoria, TipoProducto tipo,
                                   String slug, boolean activo) {
        Producto producto = new Producto();
        producto.setPerfumeria(perfumeria);
        producto.setMarca(marca);
        producto.setCategoria(categoria);
        producto.setTipoProducto(tipo);
        producto.setNombre("Sauvage");
        producto.setSlug(slug);
        producto.setGenero(Genero.HOMBRE);
        producto.setMililitros(100);
        producto.setPrecio(new BigDecimal("150000.00"));
        producto.setStock(5);
        producto.setActivo(activo);
        return em.persist(producto);
    }
}
