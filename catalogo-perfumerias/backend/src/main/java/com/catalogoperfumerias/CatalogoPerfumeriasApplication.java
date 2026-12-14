package com.catalogoperfumerias;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

// Sin el usuario en memoria que Spring Boot crea por defecto (y cuya contraseña imprime en el log):
// los únicos usuarios son los de la tabla usuarios, con login por JWT (D-002, D-024).
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class CatalogoPerfumeriasApplication {

	public static void main(String[] args) {
		SpringApplication.run(CatalogoPerfumeriasApplication.class, args);
	}

}
