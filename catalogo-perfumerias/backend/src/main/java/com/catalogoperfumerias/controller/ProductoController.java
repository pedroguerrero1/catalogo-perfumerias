package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.ActivoRequestDTO;
import com.catalogoperfumerias.dto.OrdenProducto;
import com.catalogoperfumerias.dto.PaginaResponseDTO;
import com.catalogoperfumerias.dto.PrecioRequestDTO;
import com.catalogoperfumerias.dto.ProductoRequestDTO;
import com.catalogoperfumerias.dto.ProductoResponseDTO;
import com.catalogoperfumerias.dto.StockRequestDTO;
import com.catalogoperfumerias.security.UsuarioActual;
import com.catalogoperfumerias.service.ProductoService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Productos del panel: CRUD, listado paginado (D-025) y cambios rápidos de stock, precio y activo.
 * La perfumería sale siempre del usuario autenticado (D-021, D-024). Los errores los arma ManejadorGlobalErrores.
 */
@Tag(name = "Productos (panel)")
@RestController
@RequestMapping("/api/admin/productos")
public class ProductoController {

    static final int TAMANIO_MAXIMO = 100;

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    /**
     * Incluye los inactivos (D-009). pagina, tamanio y orden se validan acá: tamanio tiene tope para que
     * nadie pida toda la tabla de una vez, y orden es un enum para que no se pueda ordenar por cualquier campo.
     * buscar es opcional: texto parcial en el nombre del producto o de la marca, como en el catálogo (D-031).
     */
    @GetMapping
    public PaginaResponseDTO<ProductoResponseDTO> listar(
            @RequestParam(required = false)
            @Size(max = 100, message = "La búsqueda no puede superar los 100 caracteres") String buscar,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "La página no puede ser negativa") int pagina,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "El tamaño tiene que ser al menos 1")
            @Max(value = TAMANIO_MAXIMO, message = "El tamaño no puede superar " + TAMANIO_MAXIMO) int tamanio,
            @RequestParam(defaultValue = "NOMBRE") OrdenProducto orden,
            @AuthenticationPrincipal UsuarioActual usuario) {
        PageRequest pageRequest = PageRequest.of(pagina, tamanio, orden.aSort());
        return PaginaResponseDTO.desde(productoService.listar(usuario.perfumeriaId(), buscar, pageRequest));
    }

    @GetMapping("/{id}")
    public ProductoResponseDTO obtener(@PathVariable Long id, @AuthenticationPrincipal UsuarioActual usuario) {
        return productoService.obtener(id, usuario.perfumeriaId());
    }

    @PostMapping
    @ApiResponse(responseCode = "201", description = "Alta correcta. El header Location apunta al recurso nuevo")
    @ApiResponse(responseCode = "404",
            description = "La marca, categoría o tipo no existe o es de otra perfumería (D-013)")
    public ResponseEntity<ProductoResponseDTO> crear(@Valid @RequestBody ProductoRequestDTO request,
                                                     @AuthenticationPrincipal UsuarioActual usuario) {
        ProductoResponseDTO creado = productoService.crear(request, usuario.perfumeriaId());
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.id()).toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    /** PUT: reemplaza el formulario completo. El slug no cambia (D-014). */
    @PutMapping("/{id}")
    // Con un @ApiResponse declarado springdoc ya no agrega el 200 solo: hay que nombrarlo.
    @ApiResponse(responseCode = "200", description = "Cambios guardados")
    @ApiResponse(responseCode = "404",
            description = "El producto, o su marca, categoría o tipo, no existe o es de otra perfumería (D-013)")
    public ProductoResponseDTO actualizar(@PathVariable Long id,
                                          @Valid @RequestBody ProductoRequestDTO request,
                                          @AuthenticationPrincipal UsuarioActual usuario) {
        return productoService.actualizar(id, request, usuario.perfumeriaId());
    }

    // PATCH: cambios rápidos desde la grilla del panel. Cambian un solo dato sin mandar el formulario completo.

    @PatchMapping("/{id}/stock")
    public ProductoResponseDTO cambiarStock(@PathVariable Long id,
                                            @Valid @RequestBody StockRequestDTO request,
                                            @AuthenticationPrincipal UsuarioActual usuario) {
        return productoService.cambiarStock(id, request, usuario.perfumeriaId());
    }

    @PatchMapping("/{id}/precio")
    public ProductoResponseDTO cambiarPrecio(@PathVariable Long id,
                                             @Valid @RequestBody PrecioRequestDTO request,
                                             @AuthenticationPrincipal UsuarioActual usuario) {
        return productoService.cambiarPrecio(id, request, usuario.perfumeriaId());
    }

    @PatchMapping("/{id}/activo")
    public ProductoResponseDTO cambiarActivo(@PathVariable Long id,
                                             @Valid @RequestBody ActivoRequestDTO request,
                                             @AuthenticationPrincipal UsuarioActual usuario) {
        return productoService.cambiarActivo(id, request, usuario.perfumeriaId());
    }

    /**
     * Sube o reemplaza la imagen (D-003): multipart/form-data con el archivo en la parte "archivo".
     * JPG, PNG o WEBP de hasta 5 MB. Devuelve el producto con la URL nueva.
     */
    @PostMapping(path = "/{id}/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ApiResponse(responseCode = "200", description = "Imagen guardada. La anterior se borra de Cloudinary")
    @ApiResponse(responseCode = "400", description = "Sin archivo, o no es JPG, PNG ni WEBP")
    @ApiResponse(responseCode = "404", description = "El producto no existe o es de otra perfumería (D-013)")
    @ApiResponse(responseCode = "413", description = "La imagen supera los 5 MB")
    @ApiResponse(responseCode = "502", description = "Cloudinary no pudo guardar la imagen")
    public ProductoResponseDTO cambiarImagen(@PathVariable Long id,
                                             @RequestPart("archivo") MultipartFile archivo,
                                             @AuthenticationPrincipal UsuarioActual usuario) {
        return productoService.cambiarImagen(id, archivo, usuario.perfumeriaId());
    }

    @DeleteMapping("/{id}/imagen")
    public ProductoResponseDTO quitarImagen(@PathVariable Long id, @AuthenticationPrincipal UsuarioActual usuario) {
        return productoService.quitarImagen(id, usuario.perfumeriaId());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "409", description = "Tiene pedidos: no se puede eliminar, se oculta con activo = false (D-009)")
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal UsuarioActual usuario) {
        productoService.eliminar(id, usuario.perfumeriaId());
    }
}
