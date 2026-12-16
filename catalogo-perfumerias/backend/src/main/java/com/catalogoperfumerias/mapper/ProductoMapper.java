package com.catalogoperfumerias.mapper;

import com.catalogoperfumerias.dto.ProductoPublicoResponseDTO;
import com.catalogoperfumerias.dto.ProductoRequestDTO;
import com.catalogoperfumerias.dto.ProductoResponseDTO;
import com.catalogoperfumerias.entity.Producto;
import org.springframework.stereotype.Component;

/** Conversión entre Producto y sus DTOs, escrita a mano (D-022). Reusa los mappers de las relaciones. */
@Component
public class ProductoMapper {

    private final MarcaMapper marcaMapper;
    private final CategoriaMapper categoriaMapper;
    private final TipoProductoMapper tipoProductoMapper;

    public ProductoMapper(MarcaMapper marcaMapper, CategoriaMapper categoriaMapper, TipoProductoMapper tipoProductoMapper) {
        this.marcaMapper = marcaMapper;
        this.categoriaMapper = categoriaMapper;
        this.tipoProductoMapper = tipoProductoMapper;
    }

    public ProductoResponseDTO aResponse(Producto producto) {
        return new ProductoResponseDTO(
                producto.getId(),
                producto.getNombre(),
                producto.getSlug(),
                marcaMapper.aResponse(producto.getMarca()),
                categoriaMapper.aResponse(producto.getCategoria()),
                tipoProductoMapper.aResponse(producto.getTipoProducto()),
                producto.getGenero(),
                producto.getMililitros(),
                producto.getPrecio(),
                producto.getStock(),
                producto.isActivo(),
                producto.getDescripcion(),
                producto.getNotasSalida(),
                producto.getNotasCorazon(),
                producto.getNotasFondo(),
                producto.getImagenUrl());
    }

    /** Para el catálogo público: el stock se reduce a disponible o no (D-031). */
    public ProductoPublicoResponseDTO aPublico(Producto producto) {
        return new ProductoPublicoResponseDTO(
                producto.getId(),
                producto.getNombre(),
                producto.getSlug(),
                marcaMapper.aResponse(producto.getMarca()),
                categoriaMapper.aResponse(producto.getCategoria()),
                tipoProductoMapper.aResponse(producto.getTipoProducto()),
                producto.getGenero(),
                producto.getMililitros(),
                producto.getPrecio(),
                producto.getStock() > 0,
                producto.getDescripcion(),
                producto.getNotasSalida(),
                producto.getNotasCorazon(),
                producto.getNotasFondo(),
                producto.getImagenUrl());
    }

    /**
     * Copia los datos simples del request. Las relaciones no: el service las busca en la perfumería
     * antes de asignarlas (D-013). Tampoco perfumería, slug, imagen ni activo.
     */
    public void actualizar(Producto producto, ProductoRequestDTO request) {
        producto.setNombre(request.nombre().strip());
        producto.setGenero(request.genero());
        producto.setMililitros(request.mililitros());
        producto.setPrecio(request.precio());
        producto.setStock(request.stock());
        producto.setDescripcion(Textos.opcional(request.descripcion()));
        producto.setNotasSalida(Textos.opcional(request.notasSalida()));
        producto.setNotasCorazon(Textos.opcional(request.notasCorazon()));
        producto.setNotasFondo(Textos.opcional(request.notasFondo()));
    }
}
