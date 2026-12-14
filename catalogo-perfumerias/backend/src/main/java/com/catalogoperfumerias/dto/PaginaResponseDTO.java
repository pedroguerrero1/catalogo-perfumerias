package com.catalogoperfumerias.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Una página de resultados con formato propio y estable (D-025). No se devuelve el Page de Spring Data
 * directo: su JSON expone detalles internos y puede cambiar entre versiones.
 *
 * @param pagina número de página, empezando en 0
 */
public record PaginaResponseDTO<T>(
        List<T> contenido,
        int pagina,
        int tamanio,
        long totalElementos,
        int totalPaginas
) {

    public static <T> PaginaResponseDTO<T> desde(Page<T> page) {
        return new PaginaResponseDTO<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
