package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.CategoriaRequestDTO;
import com.catalogoperfumerias.dto.CategoriaResponseDTO;
import com.catalogoperfumerias.security.UsuarioActual;
import com.catalogoperfumerias.service.CategoriaService;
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
 * Categorías del panel. Solo traduce HTTP ↔ service: la perfumería sale siempre del usuario autenticado
 * (D-021, D-024), nunca de la URL ni del body. Los errores (400, 404, 409) los arma ManejadorGlobalErrores.
 * El slug no se acepta del cliente: lo genera el service al crear y no cambia al editar (D-014).
 */
@Tag(name = "Categorías (panel)")
@RestController
@RequestMapping("/api/admin/categorias")
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public List<CategoriaResponseDTO> listar(@AuthenticationPrincipal UsuarioActual usuario) {
        return categoriaService.listar(usuario.perfumeriaId());
    }

    @GetMapping("/{id}")
    public CategoriaResponseDTO obtener(@PathVariable Long id, @AuthenticationPrincipal UsuarioActual usuario) {
        return categoriaService.obtener(id, usuario.perfumeriaId());
    }

    /** 201 con el header Location apuntando a la categoría nueva, como indica REST para un alta. */
    @PostMapping
    @ApiResponse(responseCode = "201", description = "Alta correcta. El header Location apunta al recurso nuevo")
    @ApiResponse(responseCode = "409", description = "Ya existe una categoría con ese nombre en la perfumería")
    public ResponseEntity<CategoriaResponseDTO> crear(@Valid @RequestBody CategoriaRequestDTO request,
                                                  @AuthenticationPrincipal UsuarioActual usuario) {
        CategoriaResponseDTO creada = categoriaService.crear(request, usuario.perfumeriaId());
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creada.id()).toUri();
        return ResponseEntity.created(ubicacion).body(creada);
    }

    @PutMapping("/{id}")
    // Con un @ApiResponse declarado springdoc ya no agrega el 200 solo: hay que nombrarlo.
    @ApiResponse(responseCode = "200", description = "Cambios guardados")
    @ApiResponse(responseCode = "409", description = "Ya existe una categoría con ese nombre en la perfumería")
    public CategoriaResponseDTO actualizar(@PathVariable Long id,
                                       @Valid @RequestBody CategoriaRequestDTO request,
                                       @AuthenticationPrincipal UsuarioActual usuario) {
        return categoriaService.actualizar(id, request, usuario.perfumeriaId());
    }

    /** 204: se eliminó y no hay nada que devolver. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "409", description = "Tiene productos: no se puede eliminar (D-009)")
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal UsuarioActual usuario) {
        categoriaService.eliminar(id, usuario.perfumeriaId());
    }
}
