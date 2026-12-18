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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pedidos contra MySQL (catalogo_test) con el esquema de la V3: aislamiento entre perfumerías
 * y que los items se guarden con el pedido. También las consultas de productos que usa el webhook al aprobarse
 * un pago (bloqueo y descuento de stock), porque necesitan el mismo armado de perfumerías y productos. Igual que FiltradoPorPerfumeriaRepositoryTest,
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

    @Autowired
    private ProductoRepository productoRepository;

    private Perfumeria perfumeriaA;
    private Perfumeria perfumeriaB;
    private Producto productoA;
    private Producto productoB;
    private Pedido pedidoA;
    private Pedido pedidoB;

    @BeforeEach
    void crearUnPedidoPorPerfumeria() {
        perfumeriaA = crearPerfumeria("test-pedidos-a");
        perfumeriaB = crearPerfumeria("test-pedidos-b");
        productoA = crearProducto(perfumeriaA);
        productoB = crearProducto(perfumeriaB);
        pedidoA = crearPedido(perfumeriaA, "TESTPEDA01", productoA);
        pedidoB = crearPedido(perfumeriaB, "TESTPEDB01", productoB);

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

    @Test
    void listadoDelPanelSoloTraeLosDeLaPerfumeriaYFiltraPorEstado() {
        crearPedido(perfumeriaA, "TESTPAGA01", productoA, EstadoPedido.PAGADO, LocalDateTime.now());
        em.flush();
        PageRequest pagina = PageRequest.of(0, 20);

        Page<Pedido> todos = pedidoRepository.findByPerfumeriaId(perfumeriaA.getId(), pagina);
        Page<Pedido> pagados = pedidoRepository.findByPerfumeriaIdAndEstado(perfumeriaA.getId(), EstadoPedido.PAGADO, pagina);

        assertThat(todos.getContent()).extracting(Pedido::getCodigo).containsExactlyInAnyOrder("TESTPEDA01", "TESTPAGA01");
        assertThat(pagados.getContent()).extracting(Pedido::getCodigo).containsExactly("TESTPAGA01");
    }

    @Test
    void buscarParaActualizarNoEncuentraUnPedidoDeOtraPerfumeria() {
        assertThat(pedidoRepository.buscarParaActualizar(pedidoA.getId(), perfumeriaA.getId())).isPresent();
        assertThat(pedidoRepository.buscarParaActualizar(pedidoB.getId(), perfumeriaA.getId())).isEmpty();
    }

    @Test
    void vencerPendientesSoloTocaLosSinPagarConElPlazoCumplido() {
        LocalDateTime ahora = LocalDateTime.of(2026, 12, 17, 12, 0);
        Pedido vencidoA = crearPedido(perfumeriaA, "TESTVENC01", productoA, EstadoPedido.PENDIENTE_PAGO, ahora.minusMinutes(1));
        // De otra perfumería: la tarea vence los de todas.
        Pedido vencidoB = crearPedido(perfumeriaB, "TESTVENC02", productoB, EstadoPedido.PENDIENTE_PAGO, ahora);
        Pedido vigente = crearPedido(perfumeriaA, "TESTVENC03", productoA, EstadoPedido.PENDIENTE_PAGO, ahora.plusMinutes(1));
        Pedido pagado = crearPedido(perfumeriaA, "TESTVENC04", productoA, EstadoPedido.PAGADO, ahora.minusHours(1));
        em.flush();
        em.clear();

        int vencidos = pedidoRepository.vencerPendientes(ahora);

        // Los pedidos del @BeforeEach vencen dentro de 30 minutos desde la hora real, que es posterior a "ahora".
        assertThat(vencidos).isEqualTo(2);
        assertThat(estadoDe(vencidoA)).isEqualTo(EstadoPedido.VENCIDO);
        assertThat(estadoDe(vencidoB)).isEqualTo(EstadoPedido.VENCIDO);
        assertThat(estadoDe(vigente)).isEqualTo(EstadoPedido.PENDIENTE_PAGO);
        assertThat(estadoDe(pagado)).isEqualTo(EstadoPedido.PAGADO);
    }

    @Test
    void guardarPreferenciaNoPisaUnaYaGuardada() {
        // Dos pestañas pagando el mismo pedido: queda la primera preferencia.
        assertThat(pedidoRepository.guardarPreferencia(pedidoA.getId(), "pref-1")).isEqualTo(1);
        assertThat(pedidoRepository.guardarPreferencia(pedidoA.getId(), "pref-2")).isZero();
        em.clear();

        assertThat(em.find(Pedido.class, pedidoA.getId()).getMpPreferenciaId()).isEqualTo("pref-1");
        assertThat(em.find(Pedido.class, pedidoB.getId()).getMpPreferenciaId()).isNull();
    }

    @Test
    void buscarPorCodigoParaActualizarSoloEncuentraElDeLaPerfumeria() {
        // El webhook de la perfumería B no puede tocar un pedido de la A.
        assertThat(pedidoRepository.buscarPorCodigoParaActualizar("TESTPEDA01", perfumeriaA.getId()))
                .get().extracting(Pedido::getId).isEqualTo(pedidoA.getId());
        assertThat(pedidoRepository.buscarPorCodigoParaActualizar("TESTPEDA01", perfumeriaB.getId())).isEmpty();
    }

    @Test
    void bloquearParaDescontarNoTraeProductosDeOtraPerfumeria() {
        List<Producto> productos = productoRepository.bloquearParaDescontar(
                List.of(productoA.getId(), productoB.getId()), perfumeriaA.getId());

        assertThat(productos).extracting(Producto::getId).containsExactly(productoA.getId());
    }

    @Test
    void descontarStockNoDejaElStockNegativo() {
        // productoA tiene 5.
        assertThat(productoRepository.descontarStock(productoA.getId(), 3)).isEqualTo(1);
        assertThat(productoRepository.descontarStock(productoA.getId(), 3)).isZero();
        assertThat(productoRepository.descontarStock(productoA.getId(), 2)).isEqualTo(1);
        em.clear();

        assertThat(em.find(Producto.class, productoA.getId()).getStock()).isZero();
        assertThat(em.find(Producto.class, productoB.getId()).getStock()).isEqualTo(5);
    }

    private EstadoPedido estadoDe(Pedido pedido) {
        return em.find(Pedido.class, pedido.getId()).getEstado();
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
        return crearPedido(perfumeria, codigo, producto, EstadoPedido.PENDIENTE_PAGO, LocalDateTime.now().plusMinutes(30));
    }

    private Pedido crearPedido(Perfumeria perfumeria, String codigo, Producto producto,
                               EstadoPedido estado, LocalDateTime venceEn) {
        Pedido pedido = new Pedido();
        pedido.setEstado(estado);
        pedido.setPerfumeria(perfumeria);
        pedido.setCodigo(codigo);
        pedido.setCompradorNombre("Ana Pérez");
        pedido.setCompradorEmail("ana@test.com");
        pedido.setCompradorTelefono("5491122334455");
        pedido.setTipoEntrega(TipoEntrega.RETIRO);
        pedido.setTotal(new BigDecimal("300000.00"));
        pedido.setVenceEn(venceEn);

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
