package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.TipoProductoRequestDTO;
import com.catalogoperfumerias.dto.TipoProductoResponseDTO;
import com.catalogoperfumerias.security.UsuarioActual;
import com.catalogoperfumerias.service.TipoProductoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Tipos de producto del panel (EDP, EDT, Decant...). Solo traduce HTTP ↔ service: la perfumería sale siempre del usuario autenticado
 * (D-021, D-024), nunca de la URL ni del body. Los errores (400, 404, 409) los arma ManejadorGlobalErrores.
 */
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
    public ResponseEntity<TipoProductoResponseDTO> crear(@Valid @RequestBody TipoProductoRequestDTO request,
                                                  @AuthenticationPrincipal UsuarioActual usuario) {
        TipoProductoResponseDTO creado = tipoProductoService.crear(request, usuario.perfumeriaId());
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.id()).toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    @PutMapping("/{id}")
    public TipoProductoResponseDTO actualizar(@PathVariable Long id,
                                       @Valid @RequestBody TipoProductoRequestDTO request,
                                       @AuthenticationPrincipal UsuarioActual usuario) {
        return tipoProductoService.actualizar(id, request, usuario.perfumeriaId());
    }

    /** 204: se eliminó y no hay nada que devolver. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, @AuthenticationPrincipal UsuarioActual usuario) {
        tipoProductoService.eliminar(id, usuario.perfumeriaId());
        return ResponseEntity.noContent().build();
    }
}
