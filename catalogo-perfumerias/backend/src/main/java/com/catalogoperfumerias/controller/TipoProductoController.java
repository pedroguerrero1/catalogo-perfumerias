package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.TipoProductoRequestDTO;
import com.catalogoperfumerias.dto.TipoProductoResponseDTO;
import com.catalogoperfumerias.security.UsuarioActual;
import com.catalogoperfumerias.service.TipoProductoService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Tipos de producto del panel (EDP, EDT, Decant...). Solo traduce HTTP ↔ service: la perfumería sale siempre del usuario autenticado
 * (D-021, D-024), nunca de la URL ni del body. Los errores (400, 404, 409) los arma ManejadorGlobalErrores.
 */
@Tag(name = "Tipos de producto (panel)")
@RestController
@RequestMapping("/api/admin/tipos-producto")
public class TipoProductoController {

    private final TipoProductoService tipoProductoService;

    public TipoProductoController(TipoProductoService tipoProductoService) {
        this.tipoProductoService = tipoProductoService;
    }

    @GetMapping
    public List<TipoProductoResponseDTO> listar(@AuthenticationPrincipal UsuarioActual usuario) {
        return tipoProductoService.listar(usuario.perfumeriaId());
    }

    @GetMapping("/{id}")
    public TipoProductoResponseDTO obtener(@PathVariable Long id, @AuthenticationPrincipal UsuarioActual usuario) {
        return tipoProductoService.obtener(id, usuario.perfumeriaId());
    }

    /** 201 con el header Location apuntando a el tipo nuevo, como indica REST para un alta. */
    @PostMapping
    @ApiResponse(responseCode = "201", description = "Alta correcta. El header Location apunta al recurso nuevo")
    @ApiResponse(responseCode = "409", description = "Ya existe un tipo de producto con ese nombre en la perfumería")
    public ResponseEntity<TipoProductoResponseDTO> crear(@Valid @RequestBody TipoProductoRequestDTO request,
                                                  @AuthenticationPrincipal UsuarioActual usuario) {
        TipoProductoResponseDTO creado = tipoProductoService.crear(request, usuario.perfumeriaId());
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.id()).toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    @PutMapping("/{id}")
    // Con un @ApiResponse declarado springdoc ya no agrega el 200 solo: hay que nombrarlo.
    @ApiResponse(responseCode = "200", description = "Cambios guardados")
    @ApiResponse(responseCode = "409", description = "Ya existe un tipo de producto con ese nombre en la perfumería")
    public TipoProductoResponseDTO actualizar(@PathVariable Long id,
                                       @Valid @RequestBody TipoProductoRequestDTO request,
                                       @AuthenticationPrincipal UsuarioActual usuario) {
        return tipoProductoService.actualizar(id, request, usuario.perfumeriaId());
    }

    /** 204: se eliminó y no hay nada que devolver. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "409", description = "Tiene productos: no se puede eliminar (D-009)")
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal UsuarioActual usuario) {
        tipoProductoService.eliminar(id, usuario.perfumeriaId());
    }
}
