package com.catalogoperfumerias.mapper;

import com.catalogoperfumerias.dto.CategoriaRequestDTO;
import com.catalogoperfumerias.dto.CategoriaResponseDTO;
import com.catalogoperfumerias.entity.Categoria;
import org.springframework.stereotype.Component;

/** Conversión entre Categoria y sus DTOs, escrita a mano (D-022). */
@Component
public class CategoriaMapper {

    public CategoriaResponseDTO aResponse(Categoria categoria) {
        return new CategoriaResponseDTO(
                categoria.getId(), categoria.getNombre(), categoria.getSlug(), categoria.getDescripcion());
    }

    /**
     * Copia los datos editables del request. Ni la perfumería ni el slug: los asigna el service al crear
     * y después no cambian (D-014).
     */
    public void actualizar(Categoria categoria, CategoriaRequestDTO request) {
        categoria.setNombre(request.nombre().strip());
        categoria.setDescripcion(textoOpcional(request.descripcion()));
    }

    /** "   " o null → null: una descripción en blanco no es una descripción. */
    private static String textoOpcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
