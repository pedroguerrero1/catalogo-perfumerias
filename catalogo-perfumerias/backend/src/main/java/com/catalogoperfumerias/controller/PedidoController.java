package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.EstadoPedidoRequestDTO;
import com.catalogoperfumerias.dto.PaginaResponseDTO;
import com.catalogoperfumerias.dto.PedidoResponseDTO;
import com.catalogoperfumerias.dto.PedidoResumenResponseDTO;
import com.catalogoperfumerias.entity.EstadoPedido;
import com.catalogoperfumerias.security.UsuarioActual;
import com.catalogoperfumerias.service.PedidoPanelService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Pedidos del panel: listado, detalle y cambios de estado. La perfumería sale siempre del usuario autenticado
 * (D-021, D-024): un pedido de otra perfumería responde 404.
 */
@Tag(name = "Pedidos (panel)")
@RestController
@RequestMapping("/api/admin/pedidos")
public class PedidoController {

    static final int TAMANIO_MAXIMO = 100;

    /** Los más nuevos primero, con el id como desempate (D-025). Sin parámetro de orden: el panel no lo necesita. */
    static final Sort ORDEN = Sort.by(Sort.Direction.DESC, "creadoEn").and(Sort.by(Sort.Direction.DESC, "id"));

    private final PedidoPanelService pedidoPanelService;

    public PedidoController(PedidoPanelService pedidoPanelService) {
        this.pedidoPanelService = pedidoPanelService;
    }

    /** ?estado=PAGADO muestra solo esos (por ejemplo, los que hay que entregar). Sin estado, todos. */
    @GetMapping
    public PaginaResponseDTO<PedidoResumenResponseDTO> listar(
            @RequestParam(required = false) EstadoPedido estado,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "La página no puede ser negativa") int pagina,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "El tamaño tiene que ser al menos 1")
            @Max(value = TAMANIO_MAXIMO, message = "El tamaño no puede superar " + TAMANIO_MAXIMO) int tamanio,
            @AuthenticationPrincipal UsuarioActual usuario) {
        PageRequest pageRequest = PageRequest.of(pagina, tamanio, ORDEN);
        return PaginaResponseDTO.desde(pedidoPanelService.listar(usuario.perfumeriaId(), estado, pageRequest));
    }

    @GetMapping("/{id}")
    public PedidoResponseDTO obtener(@PathVariable Long id, @AuthenticationPrincipal UsuarioActual usuario) {
        return pedidoPanelService.obtener(id, usuario.perfumeriaId());
    }

    @PatchMapping("/{id}/estado")
    @ApiResponse(responseCode = "200", description = "Estado cambiado")
    @ApiResponse(responseCode = "409", description = "El cambio no está permitido desde el estado actual")
    public PedidoResponseDTO cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoPedidoRequestDTO request,
                                           @AuthenticationPrincipal UsuarioActual usuario) {
        return pedidoPanelService.cambiarEstado(id, request.estado(), usuario.perfumeriaId());
    }
}
