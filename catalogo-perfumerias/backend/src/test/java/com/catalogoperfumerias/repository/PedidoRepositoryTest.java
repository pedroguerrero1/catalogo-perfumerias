package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.Categoria;
import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.Genero;
import com.catalogoperfumerias.entity.ItemPedido;
import com.catalogoperfumerias.entity.Marca;
import com.catalogoperfumerias.entity.Pedido;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.entity.Producto;
import com.catalogoperfumerias.entity.TipoEntrega;
import com.catalogoperfumerias.entity.TipoProducto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pedidos contra MySQL (catalogo_test) con el esquema de la V3: aislamiento entre perfumerías
 * y que los items se guarden con el pedido. Igual que FiltradoPorPerfumeriaRepositoryTest,
 * cada test se deshace al final.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class PedidoRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private PedidoRepository pedidoRepository;

    private Perfumeria perfumeriaA;
    private Perfumeria perfumeriaB;
    private Pedido pedidoA;
    private Pedido pedidoB;

    @BeforeEach
    void crearUnPedidoPorPerfumeria() {
        perfumeriaA = crearPerfumeria("test-pedidos-a");
        perfumeriaB = crearPerfumeria("test-pedidos-b");
        pedidoA = crearPedido(perfumeriaA, "TESTPEDA01", crearProducto(perfumeriaA));
        pedidoB = crearPedido(perfumeriaB, "TESTPEDB01", crearProducto(perfumeriaB));

        em.flush();
        em.clear();
    }

    @Test
    void pedidoDeOtraPerfumeriaNoSeEncuentraPorId() {
        assertThat(pedidoRepository.findByIdAndPerfumeriaId(pedidoA.getId(), perfumeriaA.getId())).isPresent();
        assertThat(pedidoRepository.findByIdAndPerfumeriaId(pedidoB.getId(), perfumeriaA.getId())).isEmpty();
    }

    @Test
    void codigoDeOtraPerfumeriaNoSeEncuentra() {
        // El código existe, pero con el slug de otra perfumería tiene que dar 404.
        assertThat(pedidoRepository.findByCodigoAndPerfumeriaId("TESTPEDA01", perfumeriaA.getId())).isPresent();
        assertThat(pedidoRepository.findByCodigoAndPerfumeriaId("TESTPEDB01", perfumeriaA.getId())).isEmpty();
    }

    @Test
    void losItemsSeGuardanConElPedidoYSuPerfumeria() {
        Pedido leido = pedidoRepository.findByCodigoAndPerfumeriaId("TESTPEDA01", perfumeriaA.getId()).orElseThrow();

        assertThat(leido.getEstado()).isEqualTo(EstadoPedido.PENDIENTE_PAGO);
        assertThat(leido.getItems()).hasSize(1);
        ItemPedido item = leido.getItems().getFirst();
        assertThat(item.getPerfumeria().getId()).isEqualTo(perfumeriaA.getId());
        assertThat(item.getCantidad()).isEqualTo(2);
        assertThat(item.getSubtotal()).isEqualByComparingTo("300000.00");
    }

    @Test
    void existsByCodigoBuscaEnTodasLasPerfumerias() {
        assertThat(pedidoRepository.existsByCodigo("TESTPEDB01")).isTrue();
        assertThat(pedidoRepository.existsByCodigo("NOEXISTE00")).isFalse();
    }

    private Perfumeria crearPerfumeria(String slug) {
        Perfumeria perfumeria = new Perfumeria();
        perfumeria.setSlug(slug);
        perfumeria.setNombre("Perfumería " + slug);
        return em.persist(perfumeria);
    }

    private Producto crearProducto(Perfumeria perfumeria) {
        Marca marca = new Marca();
        marca.setPerfumeria(perfumeria);
        marca.setNombre("Dior");
        em.persist(marca);

        Categoria categoria = new Categoria();
        categoria.setPerfumeria(perfumeria);
        categoria.setNombre("Perfumes");
        categoria.setSlug("perfumes");
        em.persist(categoria);

        TipoProducto tipo = new TipoProducto();
        tipo.setPerfumeria(perfumeria);
        tipo.setNombre("EDP");
        em.persist(tipo);

        Producto producto = new Producto();
        producto.setPerfumeria(perfumeria);
        producto.setMarca(marca);
        producto.setCategoria(categoria);
        producto.setTipoProducto(tipo);
        producto.setNombre("Sauvage");
        producto.setSlug("sauvage-100ml");
        producto.setGenero(Genero.HOMBRE);
        producto.setMililitros(100);
        producto.setPrecio(new BigDecimal("150000.00"));
        producto.setStock(5);
        return em.persist(producto);
    }

    private Pedido crearPedido(Perfumeria perfumeria, String codigo, Producto producto) {
        Pedido pedido = new Pedido();
        pedido.setPerfumeria(perfumeria);
        pedido.setCodigo(codigo);
        pedido.setCompradorNombre("Ana Pérez");
        pedido.setCompradorEmail("ana@test.com");
        pedido.setCompradorTelefono("5491122334455");
        pedido.setTipoEntrega(TipoEntrega.RETIRO);
        pedido.setTotal(new BigDecimal("300000.00"));
        pedido.setVenceEn(LocalDateTime.now().plusMinutes(30));

        ItemPedido item = new ItemPedido();
        item.setProducto(producto);
        item.setNombreProducto(producto.getNombre());
        item.setMililitros(producto.getMililitros());
        item.setPrecioUnitario(producto.getPrecio());
        item.setCantidad(2);
        pedido.agregarItem(item);

        return em.persist(pedido);
    }
}
