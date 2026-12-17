package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.ActivoRequestDTO;
import com.catalogoperfumerias.dto.PrecioRequestDTO;
import com.catalogoperfumerias.dto.ProductoRequestDTO;
import com.catalogoperfumerias.dto.ProductoResponseDTO;
import com.catalogoperfumerias.dto.StockRequestDTO;
import com.catalogoperfumerias.entity.Categoria;
import com.catalogoperfumerias.entity.Marca;
import com.catalogoperfumerias.entity.Producto;
import com.catalogoperfumerias.entity.TipoProducto;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.ProductoMapper;
import com.catalogoperfumerias.repository.CategoriaRepository;
import com.catalogoperfumerias.repository.MarcaRepository;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.repository.ProductoRepository;
import com.catalogoperfumerias.repository.ProductoSpecifications;
import com.catalogoperfumerias.repository.TipoProductoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CRUD de productos del panel. Perfumería por parámetro (D-021); marca, categoría y tipo se buscan
 * en esa misma perfumería antes de asignarlos (D-013); slug fijo desde la creación (D-014).
 */
@Service
public class ProductoService {

    /** Largo de productos.slug en la V1. */
    static final int LARGO_MAXIMO_SLUG = 180;

    private final ProductoRepository productoRepository;
    private final MarcaRepository marcaRepository;
    private final CategoriaRepository categoriaRepository;
    private final TipoProductoRepository tipoProductoRepository;
    private final PerfumeriaRepository perfumeriaRepository;
    private final ProductoMapper productoMapper;

    public ProductoService(ProductoRepository productoRepository,
                           MarcaRepository marcaRepository,
                           CategoriaRepository categoriaRepository,
                           TipoProductoRepository tipoProductoRepository,
                           PerfumeriaRepository perfumeriaRepository,
                           ProductoMapper productoMapper) {
        this.productoRepository = productoRepository;
        this.marcaRepository = marcaRepository;
        this.categoriaRepository = categoriaRepository;
        this.tipoProductoRepository = tipoProductoRepository;
        this.perfumeriaRepository = perfumeriaRepository;
        this.productoMapper = productoMapper;
    }

    /**
     * Listado del panel, con inactivos (D-009) y búsqueda opcional por nombre o marca (buscar puede ser null).
     * Página y orden los arma el controller.
     */
    @Transactional(readOnly = true)
    public Page<ProductoResponseDTO> listar(Long perfumeriaId, String buscar, Pageable pageable) {
        return productoRepository.findAll(ProductoSpecifications.panel(perfumeriaId, buscar), pageable)
                .map(productoMapper::aResponse);
    }

    @Transactional(readOnly = true)
    public ProductoResponseDTO obtener(Long id, Long perfumeriaId) {
        return productoMapper.aResponse(buscar(id, perfumeriaId));
    }

    @Transactional
    public ProductoResponseDTO crear(ProductoRequestDTO request, Long perfumeriaId) {
        Producto producto = new Producto();
        producto.setPerfumeria(perfumeriaRepository.getReferenceById(perfumeriaId));
        asignarRelaciones(producto, request, perfumeriaId);
        productoMapper.actualizar(producto, request);
        producto.setSlug(GeneradorSlug.generarUnico(textoDelSlug(producto), LARGO_MAXIMO_SLUG,
                slug -> productoRepository.existsByPerfumeriaIdAndSlug(perfumeriaId, slug)));
        return productoMapper.aResponse(productoRepository.save(producto));
    }

    /** Edita el formulario completo. El slug queda igual aunque cambien nombre, marca, tipo o ml (D-014). */
    @Transactional
    public ProductoResponseDTO actualizar(Long id, ProductoRequestDTO request, Long perfumeriaId) {
        Producto producto = buscar(id, perfumeriaId);
        // Primero las relaciones: si alguna no es de la perfumería, el 404 sale antes de tocar el producto.
        asignarRelaciones(producto, request, perfumeriaId);
        productoMapper.actualizar(producto, request);
        return productoMapper.aResponse(producto);
    }

    // Cambios rápidos desde la grilla del panel: un solo dato, sin mandar el formulario completo.

    /** Guarda la cantidad que cargó el admin, no un incremento (D-017). */
    @Transactional
    public ProductoResponseDTO cambiarStock(Long id, StockRequestDTO request, Long perfumeriaId) {
        Producto producto = buscar(id, perfumeriaId);
        producto.setStock(request.stock());
        return productoMapper.aResponse(producto);
    }

    @Transactional
    public ProductoResponseDTO cambiarPrecio(Long id, PrecioRequestDTO request, Long perfumeriaId) {
        Producto producto = buscar(id, perfumeriaId);
        producto.setPrecio(request.precio());
        return productoMapper.aResponse(producto);
    }

    /** false lo oculta del catálogo público sin borrarlo (D-009). */
    @Transactional
    public ProductoResponseDTO cambiarActivo(Long id, ActivoRequestDTO request, Long perfumeriaId) {
        Producto producto = buscar(id, perfumeriaId);
        producto.setActivo(request.activo());
        return productoMapper.aResponse(producto);
    }

    /** "Producto con pedidos → 409" se agrega en la Etapa 12, cuando existan los pedidos (D-009). */
    @Transactional
    public void eliminar(Long id, Long perfumeriaId) {
        productoRepository.delete(buscar(id, perfumeriaId));
    }

    /**
     * Marca, categoría y tipo tienen que ser de la perfumería del usuario. La FK de la base no lo impide:
     * sin esta búsqueda, un id de otra perfumería quedaría asignado (D-013). Si no es de la perfumería → 404.
     */
    private void asignarRelaciones(Producto producto, ProductoRequestDTO request, Long perfumeriaId) {
        Marca marca = marcaRepository.findByIdAndPerfumeriaId(request.marcaId(), perfumeriaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Marca", request.marcaId()));
        Categoria categoria = categoriaRepository.findByIdAndPerfumeriaId(request.categoriaId(), perfumeriaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Categoría", request.categoriaId()));
        TipoProducto tipo = tipoProductoRepository.findByIdAndPerfumeriaId(request.tipoProductoId(), perfumeriaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Tipo de producto", request.tipoProductoId()));
        producto.setMarca(marca);
        producto.setCategoria(categoria);
        producto.setTipoProducto(tipo);
    }

    /**
     * "Dior" + "Sauvage" + "EDP" + 100 → "Dior Sauvage EDP 100ml" → dior-sauvage-edp-100ml (ejemplo de D-014).
     * La marca, el tipo y los ml distinguen en la URL los tamaños y versiones de un mismo perfume.
     */
    private static String textoDelSlug(Producto producto) {
        return String.join(" ",
                producto.getMarca().getNombre(),
                producto.getNombre(),
                producto.getTipoProducto().getNombre(),
                producto.getMililitros() + "ml");
    }

    /** Vacío si no existe o si es de otra perfumería: en los dos casos 404 (D-013). */
    private Producto buscar(Long id, Long perfumeriaId) {
        return productoRepository.findByIdAndPerfumeriaId(id, perfumeriaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto", id));
    }
}
