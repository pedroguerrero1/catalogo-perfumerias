package com.catalogoperfumerias.service;

import com.catalogoperfumerias.entity.Categoria;
import com.catalogoperfumerias.entity.EstadoPago;
import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.entity.Genero;
import com.catalogoperfumerias.entity.ItemPedido;
import com.catalogoperfumerias.entity.Marca;
import com.catalogoperfumerias.entity.Pedido;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.entity.Producto;
import com.catalogoperfumerias.entity.TipoEntrega;
import com.catalogoperfumerias.entity.TipoProducto;
import com.catalogoperfumerias.service.ClienteMercadoPago.PagoMercadoPago;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * El webhook con avisos simultáneos, contra MySQL de verdad (catalogo_test): lo que un test unitario no puede probar
 * es que los bloqueos (SELECT ... FOR UPDATE) de RegistroPagoService ordenen las transacciones.
 *
 * Cómo se fuerza la concurrencia sin depender de la suerte: el test toma él mismo el bloqueo de la fila por la que
 * compiten los avisos, lanza los dos y espera un momento antes de soltarlo, así los dos llegan a esperar esa fila.
 * Después verifica que cada aviso tardó al menos lo que duró el bloqueo: si alguno hubiera terminado antes, no habría
 * estado compitiendo y el test fallaría en lugar de pasar sin probar nada.
 *
 * Sin @Transactional en la clase (cada aviso necesita su propia transacción, en su propio hilo): los datos se
 * guardan de verdad y se borran al final de cada test.
 */
@SpringBootTest
@ActiveProfiles("test")
class RegistroPagoConcurrenciaTest {

    /** Cuánto retiene el test el bloqueo después de lanzar los avisos: de sobra para que los dos lleguen a esperarlo. */
    private static final long BLOQUEO_MS = 500;

    /** Lo mínimo que tiene que tardar cada aviso para asegurar que esperó el bloqueo (con margen sobre BLOQUEO_MS). */
    private static final long MINIMO_ESPERANDO_MS = 300;

    private static final BigDecimal PRECIO = new BigDecimal("150000.00");

    @Autowired
    private RegistroPagoService registroPagoService;

    @Autowired
    private TransactionTemplate transaccion;

    @Autowired
    private JdbcTemplate jdbc;

    @PersistenceContext
    private EntityManager em;

    // Uno para el bloqueo del test y dos para los avisos.
    private final ExecutorService hilos = Executors.newFixedThreadPool(3);

    private Perfumeria perfumeria;
    private Producto producto;

    @BeforeEach
    void crearPerfumeriaYProductoConStock5() {
        transaccion.executeWithoutResult(estado -> {
            perfumeria = new Perfumeria();
            perfumeria.setSlug("test-concurrencia");
            perfumeria.setNombre("Perfumería test-concurrencia");
            em.persist(perfumeria);
            producto = crearProducto(perfumeria, 5);
        });
    }

    @AfterEach
    void borrarLoCreado() {
        hilos.shutdownNow();
        Long id = perfumeria.getId();
        for (String tabla : List.of("pagos", "items_pedido", "pedidos", "productos", "tipos_producto", "categorias",
                "marcas")) {
            jdbc.update("DELETE FROM " + tabla + " WHERE perfumeria_id = ?", id);
        }
        jdbc.update("DELETE FROM perfumerias WHERE id = ?", id);
    }

    @Test
    void elMismoPagoAprobadoDosVecesALaVezDescuentaElStockUnaSolaVez() throws Exception {
        Pedido pedido = crearPedido("TESTCONC01", 2);
        PagoMercadoPago aprobado = aprobado("990000001", "TESTCONC01", 2);

        // Los dos avisos compiten por el pedido.
        List<Long> duraciones = competir("SELECT id FROM pedidos WHERE id = ? FOR UPDATE", pedido.getId(),
                () -> registroPagoService.registrar(perfumeria.getId(), aprobado),
                () -> registroPagoService.registrar(perfumeria.getId(), aprobado));

        assertThat(duraciones).allSatisfy(ms -> assertThat(ms).isGreaterThanOrEqualTo(MINIMO_ESPERANDO_MS));
        assertThat(stock()).isEqualTo(3);
        assertThat(estadoDe(pedido)).isEqualTo(EstadoPedido.PAGADO);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM pagos WHERE mp_pago_id = ?", Integer.class, "990000001"))
                .isEqualTo(1);
    }

    @Test
    void dosPedidosQueSePaganALaVezNoVendenMasStockDelQueHay() throws Exception {
        // Cada uno se creó cuando había 5 (el pedido valida stock pero no lo reserva, D-017); juntos piden 6.
        Pedido primero = crearPedido("TESTCONC02", 3);
        Pedido segundo = crearPedido("TESTCONC03", 3);

        // Cada aviso bloquea su propio pedido sin esperar: compiten por el producto.
        List<Long> duraciones = competir("SELECT id FROM productos WHERE id = ? FOR UPDATE", producto.getId(),
                () -> registroPagoService.registrar(perfumeria.getId(), aprobado("990000002", "TESTCONC02", 3)),
                () -> registroPagoService.registrar(perfumeria.getId(), aprobado("990000003", "TESTCONC03", 3)));

        assertThat(duraciones).allSatisfy(ms -> assertThat(ms).isGreaterThanOrEqualTo(MINIMO_ESPERANDO_MS));
        // El que llegó primero se lleva 3; el otro encuentra 2 y queda para que el admin lo resuelva.
        assertThat(stock()).isEqualTo(2);
        assertThat(List.of(estadoDe(primero), estadoDe(segundo)))
                .containsExactlyInAnyOrder(EstadoPedido.PAGADO, EstadoPedido.REQUIERE_REVISION);
    }

    /**
     * Toma el bloqueo de una fila en una transacción propia, lanza los avisos, los deja esperar BLOQUEO_MS y suelta.
     *
     * @return cuánto tardó cada aviso, en milisegundos
     */
    private List<Long> competir(String consultaQueBloquea, Long idBloqueado, Runnable... avisos) throws Exception {
        CountDownLatch bloqueado = new CountDownLatch(1);
        CountDownLatch soltar = new CountDownLatch(1);
        Future<?> bloqueo = hilos.submit(() -> transaccion.executeWithoutResult(estado -> {
            jdbc.queryForObject(consultaQueBloquea, Long.class, idBloqueado);
            bloqueado.countDown();
            esperar(soltar);
        }));
        assertThat(bloqueado.await(10, SECONDS)).isTrue();

        CountDownLatch arrancaron = new CountDownLatch(avisos.length);
        List<Future<Long>> enCurso = new ArrayList<>();
        for (Runnable aviso : avisos) {
            enCurso.add(hilos.submit(() -> {
                arrancaron.countDown();
                long inicio = System.nanoTime();
                aviso.run();
                return (System.nanoTime() - inicio) / 1_000_000;
            }));
        }
        assertThat(arrancaron.await(10, SECONDS)).isTrue();
        Thread.sleep(BLOQUEO_MS);
        soltar.countDown();
        bloqueo.get(10, SECONDS);

        List<Long> duraciones = new ArrayList<>();
        for (Future<Long> aviso : enCurso) {
            // Si un aviso lanzó una excepción, get la relanza y el test falla con la causa.
            duraciones.add(aviso.get(30, SECONDS));
        }
        return duraciones;
    }

    private static void esperar(CountDownLatch senial) {
        try {
            senial.await(30, SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private Integer stock() {
        return jdbc.queryForObject("SELECT stock FROM productos WHERE id = ?", Integer.class, producto.getId());
    }

    private EstadoPedido estadoDe(Pedido pedido) {
        return EstadoPedido.valueOf(
                jdbc.queryForObject("SELECT estado FROM pedidos WHERE id = ?", String.class, pedido.getId()));
    }

    private static PagoMercadoPago aprobado(String mpPagoId, String codigo, int cantidad) {
        return new PagoMercadoPago(mpPagoId, EstadoPago.APROBADO, "accredited",
                PRECIO.multiply(BigDecimal.valueOf(cantidad)), "visa", OffsetDateTime.now(), codigo);
    }

    private Pedido crearPedido(String codigo, int cantidad) {
        return transaccion.execute(estado -> {
            Pedido pedido = new Pedido();
            pedido.setPerfumeria(em.getReference(Perfumeria.class, perfumeria.getId()));
            pedido.setCodigo(codigo);
            pedido.setCompradorNombre("Ana Pérez");
            pedido.setCompradorEmail("ana@test.com");
            pedido.setCompradorTelefono("5491122334455");
            pedido.setTipoEntrega(TipoEntrega.RETIRO);
            pedido.setTotal(PRECIO.multiply(BigDecimal.valueOf(cantidad)));
            pedido.setVenceEn(LocalDateTime.now().plusMinutes(30));

            ItemPedido item = new ItemPedido();
            item.setProducto(em.getReference(Producto.class, producto.getId()));
            item.setNombreProducto("Sauvage");
            item.setMililitros(100);
            item.setPrecioUnitario(PRECIO);
            item.setCantidad(cantidad);
            pedido.agregarItem(item);

            em.persist(pedido);
            return pedido;
        });
    }

    private Producto crearProducto(Perfumeria perfumeria, int stock) {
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

        Producto nuevo = new Producto();
        nuevo.setPerfumeria(perfumeria);
        nuevo.setMarca(marca);
        nuevo.setCategoria(categoria);
        nuevo.setTipoProducto(tipo);
        nuevo.setNombre("Sauvage");
        nuevo.setSlug("sauvage-100ml");
        nuevo.setGenero(Genero.HOMBRE);
        nuevo.setMililitros(100);
        nuevo.setPrecio(PRECIO);
        nuevo.setStock(stock);
        em.persist(nuevo);
        return nuevo;
    }
}
