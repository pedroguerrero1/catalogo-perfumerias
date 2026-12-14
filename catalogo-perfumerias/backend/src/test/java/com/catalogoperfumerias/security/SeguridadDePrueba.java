package com.catalogoperfumerias.security;

import com.catalogoperfumerias.repository.UsuarioRepository;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Para los @WebMvcTest: carga las reglas reales de SecurityConfig con las dependencias de JwtFiltro mockeadas.
 * Sin header Authorization el filtro no hace nada, así que los tests se autentican con UsuarioDePrueba.
 * Si un test necesita controlar los mocks (como JwtFiltroTest), los pide con @Autowired.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Import(SecurityConfig.class)
@MockitoBean(types = {JwtService.class, UsuarioRepository.class})
public @interface SeguridadDePrueba {
}
