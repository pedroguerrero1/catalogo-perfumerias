package com.catalogoperfumerias.repository;

import com.catalogoperfumerias.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    // Login (Etapa 7). El email es único en todo el sistema, no por perfumería:
    // así el login no necesita saber de qué perfumería es el usuario.
    Optional<Usuario> findByEmail(String email);
}
