package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.ActivoRequestDTO;
import com.catalogoperfumerias.dto.PrecioRequestDTO;
import com.catalogoperfumerias.dto.ProductoRequestDTO;
import com.catalogoperfumerias.dto.ProductoResponseDTO;
import com.catalogoperfumerias.dto.StockRequestDTO;
import com.catalogoperfumerias.entity.Categoria;
import com.catalogoperfumerias.entity.Genero;
import com.catalogoperfumerias.entity.Marca;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.entity.Producto;
import com.catalogoperfumerias.entity.TipoProducto;
import com.catalogoperfumerias.exception.ImagenInvalidaException;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.CategoriaMapper;
import com.catalogoperfumerias.mapper.MarcaMapper;
import com.catalogoperfumerias.mapper.ProductoMapper;
import com.catalogoperfumerias.mapper.TipoProductoMapper;
import com.catalogoperfumerias.repository.CategoriaRepository;
import com.catalogoperfumerias.repository.ItemPedidoRepository;
import com.catalogoperfumerias.repository.MarcaRepository;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.repository.ProductoRepository;
import com.catalogoperfumerias.repository.TipoProductoRepository;
import com.catalogoperfumerias.service.ImagenService.ImagenDescartada;
import com.catalogoperfumerias.service.ImagenService.ImagenSubida;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios de ProductoService: repositorios mockeados, mappers reales.
 * La perfumería A tiene la marca 10 (Dior), la categoría 30 (Perfumes) y el tipo 20 (EDP).
 */
@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    private static final Long PERFUMERIA_A = 1L;
    private static final Long PERFUMERIA_B = 2L;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private MarcaRepository marcaRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private TipoProductoRepository tipoProductoRepository;

    @Mock
    private PerfumeriaRepository perfumeriaRepository;

    @Mock
    private ItemPedidoRepository itemPedidoRepository;

    @Mock
    private ImagenService imagenService;

    @Mock
    private ApplicationEventPublisher eventos;

    private final MockMultipartFile foto = new MockMultipartFile("archivo", "sauvage.jpg", "image/jpeg",
            new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});

    private ProductoService productoService;

    private final Marca dior = marca(10L, "Dior");
    private final Categoria perfumes = categoria(30L, "Perfumes");
    private final TipoProducto edp = tipo(20L, "EDP");

    @BeforeEach
    void setUp() {
        ProductoMapper mapper = new ProductoMapper(new MarcaMapper(), new CategoriaMapper(), new TipoProductoMapper());
        productoService = new ProductoService(productoRepository, marcaRepository, categoriaRepository,
                tipoProductoRepository, perfumeriaRepository, itemPedidoRepository, mapper, imagenService, eventos);
    }

    @Test
    void listarPideLaPaginaYLaConvierteEnDTOs() {
        // Qué productos entran (perfumería, búsqueda, inactivos) lo prueba CatalogoPublicoRepositoryTest contra MySQL:
        // la condición es una Specification y acá solo se comprueba que el resultado se convierte bien.
        Pageable pagina = PageRequest.of(0, 20);
        when(productoRepository.findAll(any(Specification.class), eq(pagina)))
                .thenReturn(new PageImpl<>(List.of(producto(50L, "Sauvage", "dior-sauvage-edp-100ml")), pagina, 1));

        Page<ProductoResponseDTO> productos = productoService.listar(PERFUMERIA_A, "sauv", pagina);

        assertThat(productos.getContent()).extracting(ProductoResponseDTO::slug).containsExactly("dior-sauvage-edp-100ml");
        assertThat(productos.getContent().getFirst().marca().nombre()).isEqualTo("Dior");
    }

    @Test
    void obtenerDevuelveElProductoConSusRelaciones() {
        when(productoRepository.findByIdAndPerfumeriaId(50L, PERFUMERIA_A))
                .thenReturn(Optional.of(producto(50L, "Sauvage", "dior-sauvage-edp-100ml")));

        ProductoResponseDTO respuesta = productoService.obtener(50L, PERFUMERIA_A);

        assertThat(respuesta.categoria().nombre()).isEqualTo("Perfumes");
        assertThat(respuesta.tipoProducto().nombre()).isEqualTo("EDP");
    }

    @Nested
    class Crear {

        @BeforeEach
        void relacionesDeLaPerfumeriaA() {
            relacionesEnPerfumeriaA();
        }

        @Test
        void guardaElProductoEnLaPerfumeriaRecibidaConSusRelacionesYActivo() {
            Perfumeria perfumeria = new Perfumeria();
            when(perfumeriaRepository.getReferenceById(PERFUMERIA_A)).thenReturn(perfumeria);
            guardarDevuelveLoMismo();

            ProductoResponseDTO respuesta = productoService.crear(request("  Sauvage  "), PERFUMERIA_A);

            ArgumentCaptor<Producto> guardado = ArgumentCaptor.forClass(Producto.class);
            verify(productoRepository).save(guardado.capture());
            Producto producto = guardado.getValue();
            assertThat(producto.getPerfumeria()).isSameAs(perfumeria);
            assertThat(producto.getMarca()).isSameAs(dior);
            assertThat(producto.getCategoria()).isSameAs(perfumes);
            assertThat(producto.getTipoProducto()).isSameAs(edp);
            assertThat(producto.isActivo()).isTrue();
            assertThat(respuesta.nombre()).isEqualTo("Sauvage");
            assertThat(respuesta.precio()).isEqualByComparingTo("150000.50");
            assertThat(respuesta.notasSalida()).isNull(); // venía en blanco
        }

        @Test
        void armaElSlugConMarcaNombreTipoYMililitros() {
            guardarDevuelveLoMismo();

            ProductoResponseDTO respuesta = productoService.crear(request("Sauvage"), PERFUMERIA_A);

            assertThat(respuesta.slug()).isEqualTo("dior-sauvage-edp-100ml");
        }

        @Test
        void siElSlugYaEstaUsadoEnLaPerfumeriaLeAgregaUnSufijo() {
            guardarDevuelveLoMismo();
            when(productoRepository.existsByPerfumeriaIdAndSlug(PERFUMERIA_A, "dior-sauvage-edp-100ml")).thenReturn(true);

            ProductoResponseDTO respuesta = productoService.crear(request("Sauvage"), PERFUMERIA_A);

            assertThat(respuesta.slug()).isEqualTo("dior-sauvage-edp-100ml-2");
        }
    }

    @Nested
    class Actualizar {

        @Test
        void cambiaLosDatosYLasRelacionesPeroNoElSlug() {
            Producto producto = producto(50L, "Sauvage", "dior-sauvage-edp-100ml");
            when(productoRepository.findByIdAndPerfumeriaId(50L, PERFUMERIA_A)).thenReturn(Optional.of(producto));
            Categoria decants = categoria(31L, "Decants");
            when(marcaRepository.findByIdAndPerfumeriaId(10L, PERFUMERIA_A)).thenReturn(Optional.of(dior));
            when(categoriaRepository.findByIdAndPerfumeriaId(31L, PERFUMERIA_A)).thenReturn(Optional.of(decants));
            when(tipoProductoRepository.findByIdAndPerfumeriaId(20L, PERFUMERIA_A)).thenReturn(Optional.of(edp));

            ProductoRequestDTO cambios = new ProductoRequestDTO("Sauvage Elixir", 10L, 31L, 20L, Genero.HOMBRE,
                    10, new BigDecimal("20000"), 3, null, null, null, null);
            ProductoResponseDTO respuesta = productoService.actualizar(50L, cambios, PERFUMERIA_A);

            assertThat(producto.getCategoria()).isSameAs(decants);
            assertThat(respuesta.nombre()).isEqualTo("Sauvage Elixir");
            assertThat(respuesta.mililitros()).isEqualTo(10);
            assertThat(respuesta.slug()).isEqualTo("dior-sauvage-edp-100ml");
            verify(productoRepository, never()).existsByPerfumeriaIdAndSlug(any(), any());
        }
    }

    @Nested
    class CambiosRapidos {

        private Producto producto;

        @BeforeEach
        void productoDeLaPerfumeriaA() {
            producto = producto(50L, "Sauvage", "dior-sauvage-edp-100ml");
            when(productoRepository.findByIdAndPerfumeriaId(50L, PERFUMERIA_A)).thenReturn(Optional.of(producto));
        }

        @Test
        void cambiarStockGuardaLaCantidadNuevaYNadaMas() {
            ProductoResponseDTO respuesta = productoService.cambiarStock(50L, new StockRequestDTO(0), PERFUMERIA_A);

            assertThat(respuesta.stock()).isZero();
            assertThat(respuesta.precio()).isEqualByComparingTo("150000.50");
            assertThat(respuesta.activo()).isTrue(); // sin stock no es lo mismo que inactivo (D-009)
        }

        @Test
        void cambiarPrecioGuardaElPrecioNuevoYNadaMas() {
            ProductoResponseDTO respuesta =
                    productoService.cambiarPrecio(50L, new PrecioRequestDTO(new BigDecimal("175000.00")), PERFUMERIA_A);

            assertThat(respuesta.precio()).isEqualByComparingTo("175000.00");
            assertThat(respuesta.stock()).isEqualTo(5);
        }

        @Test
        void cambiarActivoOcultaElProductoSinBorrarlo() {
            ProductoResponseDTO respuesta = productoService.cambiarActivo(50L, new ActivoRequestDTO(false), PERFUMERIA_A);

            assertThat(respuesta.activo()).isFalse();
            verify(productoRepository, never()).delete(any(Producto.class));
        }
    }

    @Test
    void eliminarBorraElProductoDeLaPerfumeria() {
        Producto producto = producto(50L, "Sauvage", "dior-sauvage-edp-100ml");
        when(productoRepository.findByIdAndPerfumeriaId(50L, PERFUMERIA_A)).thenReturn(Optional.of(producto));

        productoService.eliminar(50L, PERFUMERIA_A);

        verify(productoRepository).delete(producto);
        verifyNoInteractions(eventos); // no tenía imagen
    }

    @Test
    void eliminarUnProductoConPedidosResponde409YNoBorraNada() {
        Producto producto = producto(50L, "Sauvage", "dior-sauvage-edp-100ml");
        producto.setImagenId("perfumerias/1/productos/foto");
        when(productoRepository.findByIdAndPerfumeriaId(50L, PERFUMERIA_A)).thenReturn(Optional.of(producto));
        when(itemPedidoRepository.existsByProductoId(50L)).thenReturn(true);

        assertThatThrownBy(() -> productoService.eliminar(50L, PERFUMERIA_A))
                .isInstanceOf(ConflictoException.class)
                .hasMessageContaining("tiene pedidos");
        verify(productoRepository, never()).delete(any(Producto.class));
        verifyNoInteractions(eventos); // la imagen tampoco se descarta
    }

    @Test
    void eliminarUnProductoConImagenLaDescarta() {
        Producto producto = producto(50L, "Sauvage", "dior-sauvage-edp-100ml");
        producto.setImagenId("perfumerias/1/productos/vieja");
        when(productoRepository.findByIdAndPerfumeriaId(50L, PERFUMERIA_A)).thenReturn(Optional.of(producto));

        productoService.eliminar(50L, PERFUMERIA_A);

        verify(eventos).publishEvent(new ImagenDescartada("perfumerias/1/productos/vieja"));
    }

    @Nested
    class Imagen {

        @Test
        void cambiarImagenLaSubeALaCarpetaDeProductosDeLaPerfumeriaYLaGuarda() {
            Producto producto = producto(50L, "Sauvage", "dior-sauvage-edp-100ml");
            when(productoRepository.findByIdAndPerfumeriaId(50L, PERFUMERIA_A)).thenReturn(Optional.of(producto));
            when(imagenService.subir(foto, PERFUMERIA_A, "productos"))
                    .thenReturn(new ImagenSubida("https://res.cloudinary.com/nueva.jpg", "perfumerias/1/productos/nueva"));

            ProductoResponseDTO respuesta = productoService.cambiarImagen(50L, foto, PERFUMERIA_A);

            assertThat(respuesta.imagenUrl()).isEqualTo("https://res.cloudinary.com/nueva.jpg");
            assertThat(producto.getImagenId()).isEqualTo("perfumerias/1/productos/nueva");
            verifyNoInteractions(eventos); // no había una anterior que borrar
        }

        @Test
        void cambiarImagenDescartaLaAnterior() {
            Producto producto = conImagen(producto(50L, "Sauvage", "dior-sauvage-edp-100ml"));
            when(productoRepository.findByIdAndPerfumeriaId(50L, PERFUMERIA_A)).thenReturn(Optional.of(producto));
            when(imagenService.subir(foto, PERFUMERIA_A, "productos"))
                    .thenReturn(new ImagenSubida("https://res.cloudinary.com/nueva.jpg", "perfumerias/1/productos/nueva"));

            productoService.cambiarImagen(50L, foto, PERFUMERIA_A);

            // Se borra después del commit (ImagenService.alDescartarse), no acá.
            verify(eventos).publishEvent(new ImagenDescartada("perfumerias/1/productos/vieja"));
            verify(imagenService, never()).borrar(any());
        }

        @Test
        void siLaImagenEsInvalidaNoCambiaNadaNiDescartaLaAnterior() {
            Producto producto = conImagen(producto(50L, "Sauvage", "dior-sauvage-edp-100ml"));
            when(productoRepository.findByIdAndPerfumeriaId(50L, PERFUMERIA_A)).thenReturn(Optional.of(producto));
            when(imagenService.subir(foto, PERFUMERIA_A, "productos"))
                    .thenThrow(new ImagenInvalidaException("No es una imagen"));

            assertThatThrownBy(() -> productoService.cambiarImagen(50L, foto, PERFUMERIA_A))
                    .isInstanceOf(ImagenInvalidaException.class);
            assertThat(producto.getImagenId()).isEqualTo("perfumerias/1/productos/vieja");
            verifyNoInteractions(eventos);
        }

        @Test
        void quitarImagenLaVaciaYDescartaLaAnterior() {
            Producto producto = conImagen(producto(50L, "Sauvage", "dior-sauvage-edp-100ml"));
            when(productoRepository.findByIdAndPerfumeriaId(50L, PERFUMERIA_A)).thenReturn(Optional.of(producto));

            ProductoResponseDTO respuesta = productoService.quitarImagen(50L, PERFUMERIA_A);

            assertThat(respuesta.imagenUrl()).isNull();
            assertThat(producto.getImagenId()).isNull();
            verify(eventos).publishEvent(new ImagenDescartada("perfumerias/1/productos/vieja"));
        }

        @Test
        void quitarImagenSinImagenNoEsUnError() {
            when(productoRepository.findByIdAndPerfumeriaId(50L, PERFUMERIA_A))
                    .thenReturn(Optional.of(producto(50L, "Sauvage", "dior-sauvage-edp-100ml")));

            ProductoResponseDTO respuesta = productoService.quitarImagen(50L, PERFUMERIA_A);

            assertThat(respuesta.imagenUrl()).isNull();
            verifyNoInteractions(eventos);
        }

        private Producto conImagen(Producto producto) {
            producto.setImagenUrl("https://res.cloudinary.com/vieja.jpg");
            producto.setImagenId("perfumerias/1/productos/vieja");
            return producto;
        }
    }

    /**
     * Dos frentes: el producto 50 es de A y no se puede tocar desde B; y las relaciones del request
     * tienen que ser de la perfumería del usuario aunque el id exista en otra (D-013).
     */
    @Nested
    class AislamientoEntrePerfumerias {

        @Test
        void crearConUnaMarcaDeOtraPerfumeriaLanzaNoEncontradoYNoGuarda() {
            // La marca 10 es de A: buscada en B no aparece.
            when(marcaRepository.findByIdAndPerfumeriaId(10L, PERFUMERIA_B)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productoService.crear(request("Sauvage"), PERFUMERIA_B))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessageContaining("Marca");
            verify(productoRepository, never()).save(any());
        }

        @Test
        void crearConUnaCategoriaDeOtraPerfumeriaLanzaNoEncontradoYNoGuarda() {
            when(marcaRepository.findByIdAndPerfumeriaId(10L, PERFUMERIA_A)).thenReturn(Optional.of(dior));
            when(categoriaRepository.findByIdAndPerfumeriaId(30L, PERFUMERIA_A)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productoService.crear(request("Sauvage"), PERFUMERIA_A))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessageContaining("Categoría");
            verify(productoRepository, never()).save(any());
        }

        @Test
        void crearConUnTipoDeOtraPerfumeriaLanzaNoEncontradoYNoGuarda() {
            when(marcaRepository.findByIdAndPerfumeriaId(10L, PERFUMERIA_A)).thenReturn(Optional.of(dior));
            when(categoriaRepository.findByIdAndPerfumeriaId(30L, PERFUMERIA_A)).thenReturn(Optional.of(perfumes));
            when(tipoProductoRepository.findByIdAndPerfumeriaId(20L, PERFUMERIA_A)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productoService.crear(request("Sauvage"), PERFUMERIA_A))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessageContaining("Tipo de producto");
            verify(productoRepository, never()).save(any());
        }

        @Test
        void actualizarConUnaRelacionDeOtraPerfumeriaLanzaNoEncontradoYNoCambiaNada() {
            Producto producto = producto(50L, "Sauvage", "dior-sauvage-edp-100ml");
            when(productoRepository.findByIdAndPerfumeriaId(50L, PERFUMERIA_A)).thenReturn(Optional.of(producto));
            when(marcaRepository.findByIdAndPerfumeriaId(10L, PERFUMERIA_A)).thenReturn(Optional.of(dior));
            when(categoriaRepository.findByIdAndPerfumeriaId(30L, PERFUMERIA_A)).thenReturn(Optional.of(perfumes));
            when(tipoProductoRepository.findByIdAndPerfumeriaId(99L, PERFUMERIA_A)).thenReturn(Optional.empty());

            ProductoRequestDTO conTipoAjeno = new ProductoRequestDTO("Otro nombre", 10L, 30L, 99L, Genero.HOMBRE,
                    100, new BigDecimal("1"), 0, null, null, null, null);

            assertThatThrownBy(() -> productoService.actualizar(50L, conTipoAjeno, PERFUMERIA_A))
                    .isInstanceOf(RecursoNoEncontradoException.class);
            assertThat(producto.getNombre()).isEqualTo("Sauvage");
            assertThat(producto.getTipoProducto()).isSameAs(edp);
        }

        @Nested
        class ConUnProductoDeOtraPerfumeria {

            @BeforeEach
            void productoDeOtraPerfumeria() {
                when(productoRepository.findByIdAndPerfumeriaId(50L, PERFUMERIA_B)).thenReturn(Optional.empty());
            }

            @Test
            void obtenerLanzaNoEncontrado() {
                assertThatThrownBy(() -> productoService.obtener(50L, PERFUMERIA_B))
                        .isInstanceOf(RecursoNoEncontradoException.class);
                verify(productoRepository, never()).findById(anyLong());
            }

            @Test
            void actualizarLanzaNoEncontrado() {
                assertThatThrownBy(() -> productoService.actualizar(50L, request("Otro"), PERFUMERIA_B))
                        .isInstanceOf(RecursoNoEncontradoException.class);
                verify(productoRepository, never()).save(any());
            }

            @Test
            void eliminarLanzaNoEncontradoYNoBorraNada() {
                assertThatThrownBy(() -> productoService.eliminar(50L, PERFUMERIA_B))
                        .isInstanceOf(RecursoNoEncontradoException.class);
                verify(productoRepository, never()).delete(any(Producto.class));
                verifyNoInteractions(eventos);
            }

            @Test
            void cambiarImagenLanzaNoEncontradoSinSubirNadaACloudinary() {
                assertThatThrownBy(() -> productoService.cambiarImagen(50L, foto, PERFUMERIA_B))
                        .isInstanceOf(RecursoNoEncontradoException.class);
                verifyNoInteractions(imagenService, eventos);
            }

            @Test
            void quitarImagenLanzaNoEncontradoYNoDescartaNada() {
                assertThatThrownBy(() -> productoService.quitarImagen(50L, PERFUMERIA_B))
                        .isInstanceOf(RecursoNoEncontradoException.class);
                verifyNoInteractions(imagenService, eventos);
            }

            @Test
            void cambiarStockLanzaNoEncontrado() {
                assertThatThrownBy(() -> productoService.cambiarStock(50L, new StockRequestDTO(0), PERFUMERIA_B))
                        .isInstanceOf(RecursoNoEncontradoException.class);
            }

            @Test
            void cambiarPrecioLanzaNoEncontrado() {
                assertThatThrownBy(() -> productoService.cambiarPrecio(
                        50L, new PrecioRequestDTO(BigDecimal.ONE), PERFUMERIA_B))
                        .isInstanceOf(RecursoNoEncontradoException.class);
            }

            @Test
            void cambiarActivoLanzaNoEncontrado() {
                assertThatThrownBy(() -> productoService.cambiarActivo(50L, new ActivoRequestDTO(false), PERFUMERIA_B))
                        .isInstanceOf(RecursoNoEncontradoException.class);
            }
        }
    }

    private void relacionesEnPerfumeriaA() {
        when(marcaRepository.findByIdAndPerfumeriaId(10L, PERFUMERIA_A)).thenReturn(Optional.of(dior));
        when(categoriaRepository.findByIdAndPerfumeriaId(30L, PERFUMERIA_A)).thenReturn(Optional.of(perfumes));
        when(tipoProductoRepository.findByIdAndPerfumeriaId(20L, PERFUMERIA_A)).thenReturn(Optional.of(edp));
    }

    private void guardarDevuelveLoMismo() {
        when(productoRepository.save(any(Producto.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    /** Request con marca 10, categoría 30, tipo 20 y 100 ml. */
    private static ProductoRequestDTO request(String nombre) {
        return new ProductoRequestDTO(nombre, 10L, 30L, 20L, Genero.HOMBRE, 100, new BigDecimal("150000.50"), 5,
                "Fragancia fresca y especiada", "   ", "Lavanda", "Ambroxan");
    }

    private Producto producto(Long id, String nombre, String slug) {
        Producto producto = new Producto();
        ReflectionTestUtils.setField(producto, "id", id);
        producto.setNombre(nombre);
        producto.setSlug(slug);
        producto.setMarca(dior);
        producto.setCategoria(perfumes);
        producto.setTipoProducto(edp);
        producto.setGenero(Genero.HOMBRE);
        producto.setMililitros(100);
        producto.setPrecio(new BigDecimal("150000.50"));
        producto.setStock(5);
        return producto;
    }

    private static Marca marca(Long id, String nombre) {
        Marca marca = new Marca();
        ReflectionTestUtils.setField(marca, "id", id);
        marca.setNombre(nombre);
        return marca;
    }

    private static Categoria categoria(Long id, String nombre) {
        Categoria categoria = new Categoria();
        ReflectionTestUtils.setField(categoria, "id", id);
        categoria.setNombre(nombre);
        categoria.setSlug(nombre.toLowerCase());
        return categoria;
    }

    private static TipoProducto tipo(Long id, String nombre) {
        TipoProducto tipo = new TipoProducto();
        ReflectionTestUtils.setField(tipo, "id", id);
        tipo.setNombre(nombre);
        return tipo;
    }
}
