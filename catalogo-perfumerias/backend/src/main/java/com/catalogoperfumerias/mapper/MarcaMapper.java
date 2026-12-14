package com.catalogoperfumerias.mapper;

import com.catalogoperfumerias.dto.MarcaRequestDTO;
import com.catalogoperfumerias.dto.MarcaResponseDTO;
import com.catalogoperfumerias.entity.Marca;
import org.springframework.stereotype.Component;

/** Conversión entre Marca y sus DTOs, escrita a mano (D-022). */
@Component
public class MarcaMapper {

    public MarcaResponseDTO aResponse(Marca marca) {
        return new MarcaResponseDTO(marca.getId(), marca.getNombre());
    }

    /** Copia los datos editables del request. La perfumería la asigna el service, nunca el request. */
    public void actualizar(Marca marca, MarcaRequestDTO request) {
        marca.setNombre(request.nombre().strip());
    }
}
