package pe.vidrieria.facturador;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = {"facturador.jwt-secret=tests-secret-that-is-longer-than-32-bytes", "facturador.admin-password=temporal-test-password"})
@AutoConfigureMockMvc(addFilters = false)
@Testcontainers(disabledWithoutDocker = true)
class ClientesProductosIntegracionTest {
    private static final MediaType PROBLEM_JSON = MediaType.valueOf("application/problem+json");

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
    JdbcTemplate jdbc;

    @BeforeEach
    void limpiarDatos() {
        jdbc.execute("TRUNCATE TABLE producto_precio_historial, producto, cliente RESTART IDENTITY CASCADE");
    }

    @Test
    void aceptaRucValidoPorApi() throws Exception {
        mvc.perform(post("/api/v1/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cliente(UUID.randomUUID(), "RUC", "20100070970", "Vidriería Lima")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.tipo_documento").value("RUC"));
    }

    @Test
    void rechazaRucInvalidoConProblemJson() throws Exception {
        mvc.perform(post("/api/v1/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cliente(UUID.randomUUID(), "RUC", "20100070971", "Cliente inválido")))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
            .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"))
            .andExpect(jsonPath("$.errores").isArray());
    }

    @Test
    void postEsIdempotenteYConflictaSiCambiaElContenido() throws Exception {
        UUID id = UUID.randomUUID();
        String cuerpo = cliente(id, "DNI", "12345678", "Cliente Uno");
        mvc.perform(post("/api/v1/clientes").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/clientes").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
            .andExpect(status().isOk());
        mvc.perform(post("/api/v1/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cliente(id, "DNI", "12345678", "Otro nombre")))
            .andExpect(status().isConflict())
            .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
    }

    @Test
    void documentoDuplicadoProduce409ProblemJson() throws Exception {
        mvc.perform(post("/api/v1/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cliente(UUID.randomUUID(), "DNI", "12345678", "Primero")))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cliente(UUID.randomUUID(), "DNI", "12345678", "Duplicado")))
            .andExpect(status().isConflict())
            .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
            .andExpect(jsonPath("$.codigo").value("CONFLICTO"));
    }

    @Test
    void buscaPorNombreONumeroYPaginaEnBaseDeDatos() throws Exception {
        crearCliente("DNI", "12345678", "Vidrio Norte");
        crearCliente("DNI", "87654321", "Ferretería Sur");
        crearCliente("DNI", "11223344", "Vidriería Central");

        mvc.perform(get("/api/v1/clientes").param("q", "87654321"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/api/v1/clientes").param("page", "0").param("size", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(1)))
            .andExpect(jsonPath("$.total").value(3))
            .andExpect(jsonPath("$.page").value(0))
            .andExpect(jsonPath("$.size").value(1));
    }

    @Test
    void filtraPorActualizadoDesdeEIncluyeInactivosCuandoSeSolicita() throws Exception {
        UUID id = crearCliente("DNI", "12345678", "Cliente sincronizable");
        mvc.perform(patch("/api/v1/clientes/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"activo\":false}"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/v1/clientes").param("incluir_inactivos", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/api/v1/clientes"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/api/v1/clientes").param("actualizado_desde", "2999-01-01T00:00:00Z")
                .param("incluir_inactivos", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void actualizacionDePrecioInsertaFilaEnHistorial() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON)
                .content(producto(id, "Vidrio 6 mm", "10.00")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.precio_con_igv").value("10.00"));
        mvc.perform(patch("/api/v1/productos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"precio_con_igv\":\"12.50\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.precio_con_igv").value("12.50"));
        org.junit.jupiter.api.Assertions.assertEquals(2,
            jdbc.queryForObject("SELECT count(*) FROM producto_precio_historial WHERE producto_id = ?",
                Long.class, id));
    }

    @Test
    void productosSonIdempotentesYSoportanBusquedaPaginacionYFiltros() throws Exception {
        UUID primero = UUID.randomUUID();
        String cuerpo = producto(primero, "Vidrio incoloro", "10.00");
        mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
            .andExpect(status().isOk());
        mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON)
                .content(producto(primero, "Vidrio templado", "10.00")))
            .andExpect(status().isConflict());

        UUID segundo = UUID.randomUUID();
        mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON)
                .content(producto(segundo, "Espejo 4 mm", "20.00")))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/productos").param("q", "incoloro"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/api/v1/productos").param("page", "0").param("size", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(1)))
            .andExpect(jsonPath("$.total").value(2));
        mvc.perform(patch("/api/v1/productos/{id}", primero).contentType(MediaType.APPLICATION_JSON)
                .content("{\"activo\":false}"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/v1/productos"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/api/v1/productos").param("incluir_inactivos", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/api/v1/productos").param("incluir_inactivos", "true")
                .param("actualizado_desde", "2999-01-01T00:00:00Z"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void erroresIncluyenProblemJsonCodigoYListaErrores() throws Exception {
        mvc.perform(post("/api/v1/clientes").contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":\"no-es-uuid\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
            .andExpect(jsonPath("$.codigo").isNotEmpty())
            .andExpect(jsonPath("$.errores").isArray());
    }

    private UUID crearCliente(String tipo, String numero, String nombre) throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(post("/api/v1/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cliente(id, tipo, numero, nombre)))
            .andExpect(status().isCreated());
        return id;
    }

    private static String cliente(UUID id, String tipo, String numero, String nombre) {
        return "{\"id\":\"" + id + "\",\"tipo_documento\":\"" + tipo
            + "\",\"numero_documento\":\"" + numero + "\",\"nombre\":\"" + nombre
            + "\",\"frecuente\":false}";
    }

    private static String producto(UUID id, String nombre, String precio) {
        return "{\"id\":\"" + id + "\",\"nombre\":\"" + nombre
            + "\",\"tipo_precio\":\"POR_UNIDAD\",\"precio_con_igv\":\""
            + precio + "\",\"unidad_sunat\":\"UNIDAD\"}";
    }
}
