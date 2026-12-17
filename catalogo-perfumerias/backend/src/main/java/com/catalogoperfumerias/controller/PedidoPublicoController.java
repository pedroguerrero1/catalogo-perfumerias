package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.PedidoPublicoResponseDTO;
import com.catalogoperfumerias.dto.PedidoRequestDTO;
import com.catalogoperfumerias.service.PedidoService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Pedidos del catálogo público (D-016): el comprador confirma el carrito sin cuenta y después ve el pedido por código.
 * Sin login: abierto por la regla /api/publico/** de SecurityConfig. La perfumería sale del slug de la URL.
 */
@Tag(name = "Pedidos (catálogo público)")
@RestController
@RequestMapping("/api/publico/{slug}/pedidos")
public class PedidoPublicoController {

    private final PedidoService pedidoService;

    public PedidoPublicoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    /** Precios, total y stock salen de la base: el body solo trae productos, cantidades y datos del comprador. */
    @PostMapping
    @ApiResponse(responseCode = "201", description = "Pedido creado y pendiente de pago. Location apunta a su código")
    @ApiResponse(responseCode = "400", description = "Datos del comprador inválidos, envío sin dirección o producto repetido")
    @ApiResponse(responseCode = "404", description = "Perfumería o producto inexistente, inactivo o de otra perfumería")
    @ApiResponse(responseCode = "409", description = "Un producto no tiene stock suficiente")
    public ResponseEntity<PedidoPublicoResponseDTO> crear(@PathVariable String slug,
                                                          @Valid @RequestBody PedidoRequestDTO request) {
        PedidoPublicoResponseDTO creado = pedidoService.crear(slug, request);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{codigo}").buildAndExpand(creado.codigo()).toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    /** Solo estado, items y total: nunca los datos del comprador. */
    @GetMapping("/{codigo}")
    @ApiResponse(responseCode = "200", description = "El pedido")
    @ApiResponse(responseCode = "404", description = "Código inexistente o de otra perfumería")
    public PedidoPublicoResponseDTO obtener(@PathVariable String slug, @PathVariable String codigo) {
        return pedidoService.obtenerPublico(slug, codigo);
    }
}
