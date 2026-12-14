package com.catalogoperfumerias.mapper;

import com.catalogoperfumerias.dto.TipoProductoRequestDTO;
import com.catalogoperfumerias.dto.TipoProductoResponseDTO;
import com.catalogoperfumerias.entity.TipoProducto;
import org.springframework.stereotype.Component;

/** Conversión entre TipoProducto y sus DTOs, escrita a mano (D-022). */
@Component
public class TipoProductoMapper {

    public TipoProductoResponseDTO aResponse(TipoProducto tipo) {
        return new TipoProductoResponseDTO(tipo.getId(), tipo.getNombre());
    }

    /** Copia los datos editables del request. La perfumería la asigna el service, nunca el request. */
    public void actualizar(TipoProducto tipo, TipoProductoRequestDTO request) {
        tipo.setNombre(request.nombre().strip());
    }
}
