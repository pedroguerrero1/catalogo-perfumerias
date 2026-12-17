package com.catalogoperfumerias.mapper;

import com.catalogoperfumerias.dto.CredencialesMercadoPagoResponseDTO;
import com.catalogoperfumerias.entity.CredencialesMercadoPago;
import org.springframework.stereotype.Component;

/**
 * Conversión de CredencialesMercadoPago a su DTO, escrita a mano (D-022).
 * Solo en esa dirección: el request trae texto plano y lo cifra el service, que es quien tiene el cifrador.
 */
@Component
public class CredencialesMercadoPagoMapper {

    public CredencialesMercadoPagoResponseDTO aResponse(CredencialesMercadoPago credenciales) {
        return new CredencialesMercadoPagoResponseDTO(true, credenciales.getModo(), credenciales.isActivo());
    }
}
