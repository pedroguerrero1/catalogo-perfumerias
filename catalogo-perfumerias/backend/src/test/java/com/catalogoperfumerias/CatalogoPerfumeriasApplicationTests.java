package com.catalogoperfumerias;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class CatalogoPerfumeriasApplicationTests {

	// Levanta el contexto completo: Flyway aplica las migraciones en catalogo_test
	// y Hibernate valida (ddl-auto: validate) que las entidades coincidan con las tablas.
	@Test
	void contextLoads() {
	}

}
