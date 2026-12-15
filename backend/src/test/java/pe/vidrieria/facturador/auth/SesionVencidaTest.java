package pe.vidrieria.facturador.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Una sesion vencida tiene que distinguirse de una venta rechazada.
 *
 * Con 403 la app no podia: trataba cualquier 4xx como "el servidor no quiere
 * esta venta", la marcaba RECHAZADA y la sacaba de la cola. Tres ventas reales
 * se perdieron asi el 2026-12-15, solo porque el token habia cumplido sus 8
 * horas. El 401 es lo que le permite a la app pedir iniciar sesion de nuevo en
 * vez de dar la venta por muerta.
 */
@SpringBootTest(properties = {
    "facturador.jwt-secret=" + SesionVencidaTest.SECRETO,
    "facturador.admin-password=temporal-test-password"
})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class SesionVencidaTest {
    static final String SECRETO = "tests-secret-that-is-longer-than-32-bytes";

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17")
        .withDatabaseName("facturador")
        .withUsername("facturador")
        .withPassword("facturador");

    @DynamicPropertySource
    static void configurarBaseDeDatos(DynamicPropertyRegistry propiedades) {
        propiedades.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        propiedades.add("spring.datasource.username", POSTGRES::getUsername);
        propiedades.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JwtServicio jwt;

    @Test
    void sinTokenResponde401() throws Exception {
        mvc.perform(get("/api/v1/clientes")).andExpect(status().isUnauthorized());
    }

    @Test
    void conTokenVencidoResponde401YNo403() throws Exception {
        // Mismo secreto, firma valida: lo unico malo es que ya expiro.
        var vencido = new JwtServicio(SECRETO, -1).emitir("admin");
        mvc.perform(get("/api/v1/clientes").header("Authorization", "Bearer " + vencido))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void conTokenValidoDejaPasar() throws Exception {
        mvc.perform(get("/api/v1/clientes").header("Authorization", "Bearer " + jwt.emitir("admin")))
            .andExpect(status().isOk());
    }
}
