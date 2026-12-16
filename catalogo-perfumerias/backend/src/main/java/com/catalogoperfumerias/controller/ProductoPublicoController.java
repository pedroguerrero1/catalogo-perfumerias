package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.FiltroCatalogoDTO;
import com.catalogoperfumerias.dto.OrdenProductoPublico;
import com.catalogoperfumerias.dto.PaginaResponseDTO;
import com.catalogoperfumerias.dto.ProductoPublicoResponseDTO;
import com.catalogoperfumerias.service.ProductoPublicoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Productos del catálogo público (D-004, D-031). Sin login: abierto por la regla /api/publico/** de SecurityConfig.
 * La perfumería sale del slug de la URL; si no existe o está inactiva, el service responde 404.
 */
@Tag(name = "Catálogo público")
@RestController
@RequestMapping("/api/publico/{slug}/productos")
public class ProductoPublicoController {

    /** 24 entra justo en grillas de 2, 3 y 4 columnas. */
    static final int TAMANIO_POR_DEFECTO = 24;
    static final int TAMANIO_MAXIMO = 48;

    private final ProductoPublicoService productoPublicoService;

    public ProductoPublicoController(ProductoPublicoService productoPublicoService) {
        this.productoPublicoService = productoPublicoService;
    }

    /**
     * Listado con filtros opcionales: ?buscar=sauv&marca=3&categoria=5&genero=MUJER&precioMin=1000&precioMax=50000.
     * Los filtros llegan juntos en FiltroCatalogoDTO (Spring arma el record con los parámetros de la URL);
     * @ParameterObject hace que Swagger los muestre como parámetros sueltos y no como un objeto.
     */
    @GetMapping
    public PaginaResponseDTO<ProductoPublicoResponseDTO> listar(
            @PathVariable String slug,
            @Valid @ParameterObject FiltroCatalogoDTO filtro,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "La página no puede ser negativa") int pagina,
            @RequestParam(defaultValue = "" + TAMANIO_POR_DEFECTO)
            @Min(value = 1, message = "El tamaño tiene que ser al menos 1")
            @Max(value = TAMANIO_MAXIMO, message = "El tamaño no puede superar " + TAMANIO_MAXIMO) int tamanio,
            @RequestParam(defaultValue = "NOMBRE") OrdenProductoPublico orden) {
        PageRequest pageRequest = PageRequest.of(pagina, tamanio, orden.aSort());
        return PaginaResponseDTO.desde(productoPublicoService.listar(slug, filtro, pageRequest));
    }

    /** Inexistente, inactivo o de otra perfumería: el mismo 404. */
    @GetMapping("/{producto}")
    public ProductoPublicoResponseDTO obtener(@PathVariable String slug, @PathVariable String producto) {
        return productoPublicoService.obtener(slug, producto);
    }
}
