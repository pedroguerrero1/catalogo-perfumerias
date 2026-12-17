package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.ItemPedidoRequestDTO;
import com.catalogoperfumerias.dto.PedidoPublicoResponseDTO;
import com.catalogoperfumerias.dto.PedidoRequestDTO;
import com.catalogoperfumerias.entity.ItemPedido;
import com.catalogoperfumerias.entity.Pedido;
import com.catalogoperfumerias.entity.Producto;
import com.catalogoperfumerias.entity.TipoEntrega;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.DatosInvalidosException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.PedidoMapper;
import com.catalogoperfumerias.repository.PedidoRepository;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Pedidos del catálogo público (D-016). El comprador no tiene cuenta: la perfumería sale del slug de la URL.
 *
 * Crear un pedido no toca el stock (D-017): solo verifica que alcance. El stock se descuenta recién cuando
 * el webhook de Mercado Pago confirma el pago (Etapa 13).
 */
@Service
public class PedidoService {

    /** Sin pago en este tiempo, el pedido vence (D-016). También es el vencimiento de la preferencia de Checkout Pro. */
    static final Duration VIGENCIA = Duration.ofMinutes(30);

    private final PerfumeriaService perfumeriaService;
    private final PerfumeriaRepository perfumeriaRepository;
    private final ProductoRepository productoRepository;
    private final PedidoRepository pedidoRepository;
    private final PedidoMapper pedidoMapper;
    private final GeneradorCodigoPedido generadorCodigo;
    private final CredencialesMercadoPagoService credencialesService;
    private final Clock reloj;

    public PedidoService(PerfumeriaService perfumeriaService,
                         PerfumeriaRepository perfumeriaRepository,
                         ProductoRepository productoRepository,
                         PedidoRepository pedidoRepository,
                         PedidoMapper pedidoMapper,
                         GeneradorCodigoPedido generadorCodigo,
                         CredencialesMercadoPagoService credencialesService,
                         Clock reloj) {
        this.perfumeriaService = perfumeriaService;
        this.perfumeriaRepository = perfumeriaRepository;
        this.productoRepository = productoRepository;
        this.pedidoRepository = pedidoRepository;
        this.pedidoMapper = pedidoMapper;
        this.generadorCodigo = generadorCodigo;
        this.credencialesService = credencialesService;
        this.reloj = reloj;
    }

    /**
     * Crea el pedido PENDIENTE_PAGO con los precios de la base.
     *
     * @throws RecursoNoEncontradoException perfumería inexistente o inactiva, o un producto que no está
     *                                      activo en esa perfumería (incluye los de otra perfumería, D-013)
     * @throws ConflictoException           la perfumería no vende online (D-036), o un producto no tiene stock suficiente
     * @throws DatosInvalidosException      envío sin dirección, o un producto repetido
     */
    @Transactional
    public PedidoPublicoResponseDTO crear(String slugPerfumeria, PedidoRequestDTO request) {
        Long perfumeriaId = perfumeriaService.obtenerIdPublico(slugPerfumeria);
        // El catálogo ya oculta los botones de compra, pero el frontend no es la barrera (CLAUDE.md):
        // sin Mercado Pago activo, un pedido nunca se podría pagar.
        if (!credencialesService.pagosHabilitados(perfumeriaId)) {
            throw new ConflictoException("Esta perfumería no tiene compras online habilitadas");
        }
        validarEntrega(request);
        Map<Long, Producto> productos = buscarProductos(request.items(), perfumeriaId);

        Pedido pedido = new Pedido();
        // getReferenceById no consulta la base: la perfumería ya se buscó por slug.
        pedido.setPerfumeria(perfumeriaRepository.getReferenceById(perfumeriaId));
        pedido.setCodigo(generadorCodigo.generarUnico(pedidoRepository::existsByCodigo));
        pedido.setCompradorNombre(request.compradorNombre().strip());
        pedido.setCompradorEmail(request.compradorEmail().strip());
        pedido.setCompradorTelefono(request.compradorTelefono());
        pedido.setTipoEntrega(request.tipoEntrega());
        // Con retiro, una dirección que haya quedado cargada en el formulario no se guarda.
        pedido.setDireccionEntrega(request.tipoEntrega() == TipoEntrega.ENVIO ? request.direccionEntrega().strip() : null);
        pedido.setVenceEn(LocalDateTime.now(reloj).plus(VIGENCIA));

        for (ItemPedidoRequestDTO itemRequest : request.items()) {
            pedido.agregarItem(crearItem(productos.get(itemRequest.productoId()), itemRequest.cantidad()));
        }
        pedido.setTotal(calcularTotal(pedido.getItems()));

        return pedidoMapper.aPublico(pedidoRepository.save(pedido));
    }

    /**
     * Página pública del pedido. El código se busca dentro de la perfumería del slug: un código real
     * con el slug de otra perfumería da el mismo 404 que uno inexistente.
     * Se acepta en minúsculas: el comprador puede tipearlo a mano desde el mensaje de WhatsApp.
     */
    @Transactional(readOnly = true)
    public PedidoPublicoResponseDTO obtenerPublico(String slugPerfumeria, String codigo) {
        Long perfumeriaId = perfumeriaService.obtenerIdPublico(slugPerfumeria);
        return pedidoRepository.findByCodigoAndPerfumeriaId(codigo.strip().toUpperCase(Locale.ROOT), perfumeriaId)
                .map(pedidoMapper::aPublico)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado: " + codigo));
    }

    private static void validarEntrega(PedidoRequestDTO request) {
        if (request.tipoEntrega() == TipoEntrega.ENVIO
                && (request.direccionEntrega() == null || request.direccionEntrega().isBlank())) {
            throw new DatosInvalidosException("direccionEntrega", "La dirección es obligatoria para envíos");
        }
    }

    /**
     * Los productos del carrito, por id, en una sola consulta. Cada uno tiene que estar activo en la perfumería:
     * si falta alguno, 404 con el mismo mensaje sea inexistente, oculto o de otra perfumería.
     */
    private Map<Long, Producto> buscarProductos(List<ItemPedidoRequestDTO> items, Long perfumeriaId) {
        List<Long> ids = items.stream().map(ItemPedidoRequestDTO::productoId).toList();
        // La tabla tiene UNIQUE (pedido_id, producto_id): un producto va una sola vez, con su cantidad.
        if (ids.stream().distinct().count() != ids.size()) {
            throw new DatosInvalidosException("items", "Cada producto puede aparecer una sola vez en el pedido");
        }

        Map<Long, Producto> productos = productoRepository.findByIdInAndPerfumeriaIdAndActivoTrue(ids, perfumeriaId)
                .stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));
        for (Long id : ids) {
            if (!productos.containsKey(id)) {
                throw new RecursoNoEncontradoException("Producto", id);
            }
        }
        return productos;
    }

    /**
     * Copia nombre, mililitros y precio del producto: el pedido muestra lo que se cobró aunque el producto cambie.
     * El mensaje de falta de stock no dice cuántas unidades quedan: el catálogo público no expone el stock (D-031).
     */
    private static ItemPedido crearItem(Producto producto, int cantidad) {
        if (producto.getStock() < cantidad) {
            throw new ConflictoException("No hay stock suficiente de " + producto.getNombre()
                    + " " + producto.getMililitros() + " ml");
        }
        ItemPedido item = new ItemPedido();
        item.setProducto(producto);
        item.setNombreProducto(producto.getNombre());
        item.setMililitros(producto.getMililitros());
        item.setPrecioUnitario(producto.getPrecio());
        item.setCantidad(cantidad);
        return item;
    }

    /** Suma de precio × cantidad. Sin envío: se coordina aparte (D-016). */
    private static BigDecimal calcularTotal(List<ItemPedido> items) {
        return items.stream()
                .map(ItemPedido::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
