package com.catalogoperfumerias.mapper;

import com.catalogoperfumerias.dto.PerfumeriaConfiguracionRequestDTO;
import com.catalogoperfumerias.dto.PerfumeriaConfiguracionResponseDTO;
import com.catalogoperfumerias.dto.PerfumeriaPublicaResponseDTO;
import com.catalogoperfumerias.entity.Perfumeria;
import org.springframework.stereotype.Component;

/** Conversión entre Perfumeria y sus DTOs, escrita a mano (D-022). */
@Component
public class PerfumeriaMapper {

    public PerfumeriaConfiguracionResponseDTO aConfiguracion(Perfumeria perfumeria) {
        return new PerfumeriaConfiguracionResponseDTO(
                perfumeria.getId(),
                perfumeria.getSlug(),
                perfumeria.getNombre(),
                perfumeria.getDescripcion(),
                perfumeria.getLogoUrl(),
                perfumeria.getColorPrincipal(),
                perfumeria.getWhatsapp(),
                perfumeria.getInstagram(),
                perfumeria.getDireccion(),
                perfumeria.getEmailContacto(),
                perfumeria.getComportamientoSinStock(),
                perfumeria.getSeoTitulo(),
                perfumeria.getSeoDescripcion());
    }

    /** Sin título o descripción SEO propios, se usan el nombre y la descripción (modelo-datos.md). */
    public PerfumeriaPublicaResponseDTO aPublica(Perfumeria perfumeria) {
        return new PerfumeriaPublicaResponseDTO(
                perfumeria.getSlug(),
                perfumeria.getNombre(),
                perfumeria.getDescripcion(),
                perfumeria.getLogoUrl(),
                perfumeria.getColorPrincipal(),
                perfumeria.getWhatsapp(),
                perfumeria.getInstagram(),
                perfumeria.getDireccion(),
                perfumeria.getEmailContacto(),
                perfumeria.getComportamientoSinStock(),
                perfumeria.getSeoTitulo() != null ? perfumeria.getSeoTitulo() : perfumeria.getNombre(),
                perfumeria.getSeoDescripcion() != null ? perfumeria.getSeoDescripcion() : perfumeria.getDescripcion());
    }

    /** Copia los datos editables. Ni slug, ni activa, ni logo: no los cambia el admin desde este formulario. */
    public void actualizar(Perfumeria perfumeria, PerfumeriaConfiguracionRequestDTO request) {
        perfumeria.setNombre(request.nombre().strip());
        perfumeria.setDescripcion(Textos.opcional(request.descripcion()));
        // El color se guarda en mayúsculas: "#c9a227" y "#C9A227" son el mismo color.
        String color = Textos.opcional(request.colorPrincipal());
        perfumeria.setColorPrincipal(color != null ? color.toUpperCase() : null);
        perfumeria.setWhatsapp(Textos.opcional(request.whatsapp()));
        perfumeria.setInstagram(Textos.opcional(request.instagram()));
        perfumeria.setDireccion(Textos.opcional(request.direccion()));
        perfumeria.setEmailContacto(Textos.opcional(request.emailContacto()));
        perfumeria.setComportamientoSinStock(request.comportamientoSinStock());
        perfumeria.setSeoTitulo(Textos.opcional(request.seoTitulo()));
        perfumeria.setSeoDescripcion(Textos.opcional(request.seoDescripcion()));
    }
}
