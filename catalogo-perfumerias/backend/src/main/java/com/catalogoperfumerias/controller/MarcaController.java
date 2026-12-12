package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.MarcaRequestDTO;
import com.catalogoperfumerias.dto.MarcaResponseDTO;
import com.catalogoperfumerias.security.UsuarioActual;
import com.catalogoperfumerias.service.MarcaService;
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
 * Marcas del panel. Solo traduce HTTP ↔ service: la perfumería sale siempre del usuario autenticado
 * (D-021, D-024), nunca de la URL ni del body. Los errores (400, 404, 409) los arma ManejadorGlobalErrores.
 */
@RestController
@RequestMapping("/api/admin/marcas")
public class MarcaController {

    private final MarcaService marcaService;

    public MarcaController(MarcaService marcaService) {
        this.marcaService = marcaService;
    }

    @GetMapping
    public List<MarcaResponseDTO> listar(@AuthenticationPrincipal UsuarioActual usuario) {
        return marcaService.listar(usuario.perfumeriaId());
    }

    @GetMapping("/{id}")
    public MarcaResponseDTO obtener(@PathVariable Long id, @AuthenticationPrincipal UsuarioActual usuario) {
        return marcaService.obtener(id, usuario.perfumeriaId());
    }

    /** 201 con el header Location apuntando a la marca nueva, como indica REST para un alta. */
    @PostMapping
    public ResponseEntity<MarcaResponseDTO> crear(@Valid @RequestBody MarcaRequestDTO request,
                                                  @AuthenticationPrincipal UsuarioActual usuario) {
        MarcaResponseDTO creada = marcaService.crear(request, usuario.perfumeriaId());
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creada.id()).toUri();
        return ResponseEntity.created(ubicacion).body(creada);
    }

    @PutMapping("/{id}")
    public MarcaResponseDTO actualizar(@PathVariable Long id,
                                       @Valid @RequestBody MarcaRequestDTO request,
                                       @AuthenticationPrincipal UsuarioActual usuario) {
        return marcaService.actualizar(id, request, usuario.perfumeriaId());
    }

    /** 204: se eliminó y no hay nada que devolver. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, @AuthenticationPrincipal UsuarioActual usuario) {
        marcaService.eliminar(id, usuario.perfumeriaId());
        return ResponseEntity.noContent().build();
    }
}
