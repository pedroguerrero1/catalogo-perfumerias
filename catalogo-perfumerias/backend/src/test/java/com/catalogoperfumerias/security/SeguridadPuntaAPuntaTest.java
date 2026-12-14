package com.catalogoperfumerias.security;

import com.catalogoperfumerias.entity.Marca;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.entity.Usuario;
import com.catalogoperfumerias.repository.MarcaRepository;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.repository.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Seguridad de punta a punta, sin mocks: login real, JWT real, JwtFiltro, controllers, services y MySQL
 * (catalogo_test). Es la prueba de que el aislamiento entre perfumerías se cumple con un usuario de verdad,
 * no solo con UsuarioDePrueba.
 *
 * No es @Transactional a propósito: así cada petición corre como en producción, con sus propias transacciones
 * (y JwtFiltro fuera de una). Los datos llevan un sufijo al azar y se borran al terminar cada test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SeguridadPuntaAPuntaTest {

    private static final String CONTRASENA = "clave-de-prueba-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PerfumeriaRepository perfumeriaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private MarcaRepository marcaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${jwt.secreto}")
    private String secretoJwt;

    private final List<Perfumeria> perfumerias = new ArrayList<>();
    private final List<Usuario> usuarios = new ArrayList<>();
    private final List<Marca> marcas = new ArrayList<>();

    private Perfumeria perfumeriaA;
    private Usuario adminA;
    private Usuario adminB;
    private Marca marcaA;
    private Marca marcaB;

    @BeforeEach
    void crearDosPerfumerias() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        perfumeriaA = crearPerfumeria("e2e-a-" + sufijo);
        Perfumeria perfumeriaB = crearPerfumeria("e2e-b-" + sufijo);
        adminA = crearAdmin(perfumeriaA, "admin-a-" + sufijo + "@test.com");
        adminB = crearAdmin(perfumeriaB, "admin-b-" + sufijo + "@test.com");
        marcaA = crearMarca(perfumeriaA, "Dior");
        marcaB = crearMarca(perfumeriaB, "Chanel");
    }

    @AfterEach
    void borrarDatos() {
        // Orden inverso por las FK (ON DELETE RESTRICT, D-015).
        marcaRepository.deleteAll(marcas);
        usuarioRepository.deleteAll(usuarios);
        perfumeriaRepository.deleteAll(perfumerias);
    }

    @Nested
    class Login {

        @Test
        void conCredencialesCorrectasElTokenAbreElPanel() throws Exception {
            String token = login(adminA.getEmail(), CONTRASENA);

            mockMvc.perform(get("/api/admin/perfumeria").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nombre").value(perfumeriaA.getNombre()));
        }

        @Test
        void conContrasenaIncorrectaResponde401() throws Exception {
            mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content(cuerpoLogin(adminA.getEmail(), "otra-contrasena")))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void elEmailNoDistingueMayusculas() throws Exception {
            // Lo resuelve la collation ai_ci de MySQL (D-015): solo se puede probar contra la base real.
            login(adminA.getEmail().toUpperCase(), CONTRASENA);
        }
    }

    @Nested
    class AislamientoEntrePerfumerias {

        @Test
        void elListadoSoloTraeLasMarcasDeLaPerfumeriaDelUsuario() throws Exception {
            mockMvc.perform(get("/api/admin/marcas").header("Authorization", "Bearer " + tokenDe(adminA)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].nombre", contains("Dior")));

            mockMvc.perform(get("/api/admin/marcas").header("Authorization", "Bearer " + tokenDe(adminB)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].nombre", contains("Chanel")));
        }

        @Test
        void leerUnaMarcaDeOtraPerfumeriaResponde404() throws Exception {
            mockMvc.perform(get("/api/admin/marcas/{id}", marcaB.getId())
                            .header("Authorization", "Bearer " + tokenDe(adminA)))
                    .andExpect(status().isNotFound());
        }

        @Test
        void editarUnaMarcaDeOtraPerfumeriaResponde404YNoLaCambia() throws Exception {
            mockMvc.perform(put("/api/admin/marcas/{id}", marcaB.getId())
                            .header("Authorization", "Bearer " + tokenDe(adminA))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nombre\": \"Modificada\"}"))
                    .andExpect(status().isNotFound());

            assertThat(marcaRepository.findById(marcaB.getId())).get()
                    .extracting(Marca::getNombre).isEqualTo("Chanel");
        }

        @Test
        void eliminarUnaMarcaDeOtraPerfumeriaResponde404YNoLaBorra() throws Exception {
            mockMvc.perform(delete("/api/admin/marcas/{id}", marcaB.getId())
                            .header("Authorization", "Bearer " + tokenDe(adminA)))
                    .andExpect(status().isNotFound());

            assertThat(marcaRepository.findById(marcaB.getId())).isPresent();
        }

        @Test
        void unaMarcaCreadaQuedaEnLaPerfumeriaDelUsuario() throws Exception {
            String respuesta = mockMvc.perform(post("/api/admin/marcas")
                            .header("Authorization", "Bearer " + tokenDe(adminB))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nombre\": \"Lancôme\"}"))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            Long id = ((Number) JsonPath.read(respuesta, "$.id")).longValue();
            marcas.add(marcaRepository.findById(id).orElseThrow());

            // El admin de B la ve; el de A no.
            mockMvc.perform(get("/api/admin/marcas/{id}", id).header("Authorization", "Bearer " + tokenDe(adminB)))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/admin/marcas/{id}", id).header("Authorization", "Bearer " + tokenDe(adminA)))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    class TokenQueYaNoSirve {

        @Test
        void sinTokenResponde401() throws Exception {
            mockMvc.perform(get("/api/admin/marcas")).andExpect(status().isUnauthorized());
        }

        @Test
        void tokenVencidoResponde401() throws Exception {
            // Firmado con la clave correcta, pero venció hace una hora.
            Instant haceNueveHoras = Instant.now().minusSeconds(9 * 3600);
            String vencido = Jwts.builder()
                    .subject(adminA.getId().toString())
                    .issuedAt(Date.from(haceNueveHoras))
                    .expiration(Date.from(haceNueveHoras.plusSeconds(8 * 3600)))
                    .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretoJwt)))
                    .compact();

            mockMvc.perform(get("/api/admin/marcas").header("Authorization", "Bearer " + vencido))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void usuarioDesactivadoDespuesDelLoginResponde401() throws Exception {
            String token = tokenDe(adminA);
            adminA.setActivo(false);
            usuarioRepository.save(adminA);

            // El token sigue vigente, pero JwtFiltro lee el usuario de la base en cada petición (D-002).
            mockMvc.perform(get("/api/admin/marcas").header("Authorization", "Bearer " + token))
                    .andExpect(status().isUnauthorized());
        }
    }

    private String tokenDe(Usuario usuario) throws Exception {
        return login(usuario.getEmail(), CONTRASENA);
    }

    private String login(String email, String contrasena) throws Exception {
        String respuesta = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoLogin(email, contrasena)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    private static String cuerpoLogin(String email, String contrasena) {
        return """
                {"email": "%s", "contrasena": "%s"}
                """.formatted(email, contrasena);
    }

    private Perfumeria crearPerfumeria(String slug) {
        Perfumeria perfumeria = new Perfumeria();
        perfumeria.setSlug(slug);
        perfumeria.setNombre("Perfumería " + slug);
        perfumerias.add(perfumeriaRepository.save(perfumeria));
        return perfumeria;
    }

    private Usuario crearAdmin(Perfumeria perfumeria, String email) {
        Usuario usuario = new Usuario();
        usuario.setPerfumeria(perfumeria);
        usuario.setEmail(email);
        usuario.setPasswordHash(passwordEncoder.encode(CONTRASENA));
        usuario.setNombre("Admin " + email);
        usuarios.add(usuarioRepository.save(usuario));
        return usuario;
    }

    private Marca crearMarca(Perfumeria perfumeria, String nombre) {
        Marca marca = new Marca();
        marca.setPerfumeria(perfumeria);
        marca.setNombre(nombre);
        marcas.add(marcaRepository.save(marca));
        return marca;
    }
}
