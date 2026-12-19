package pe.vidrieria.facturador.venta;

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
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/// El endpoint por HTTP, con el JSON tal como lo declara `contrato/openapi.yaml`.
///
/// Los demás tests de E23 llaman al service directo, así que **ninguno probaba el formato de
/// cable**: que `motivo_codigo` y `motivo_descripcion` lleguen en snake_case depende de la
/// estrategia de nombres de Jackson (`ApiConfig`), y si se rompiera, el service recibiría
/// `null` y contestaría "Motivo fuera del catálogo 09" sin que ningún test se enterara.
/// También fija los códigos HTTP que promete el contrato: 201 / 200 / 422 / 404.
@SpringBootTest(properties={"facturador.jwt-secret=tests-secret-that-is-longer-than-32-bytes","facturador.admin-password=temporal-test-password"})
@AutoConfigureMockMvc(addFilters=false)
@Testcontainers(disabledWithoutDocker=true)
class NotaCreditoHttpTest {
    private static final MediaType PROBLEM_JSON=MediaType.valueOf("application/problem+json");

    @Container static final PostgreSQLContainer POSTGRES=new PostgreSQLContainer("postgres:17")
            .withDatabaseName("facturador").withUsername("facturador").withPassword("facturador");
    @DynamicPropertySource static void db(DynamicPropertyRegistry r){
        r.add("spring.datasource.url",POSTGRES::getJdbcUrl);r.add("spring.datasource.username",POSTGRES::getUsername);
        r.add("spring.datasource.password",POSTGRES::getPassword);}

    @Autowired MockMvc mvc; @Autowired JdbcTemplate jdbc; @Autowired VentaService service;
    private UUID cliente, factura;

    @BeforeEach void preparar(){
        jdbc.execute("TRUNCATE venta_item,cuota,venta,cliente RESTART IDENTITY CASCADE");
        jdbc.update("update serie set ultimo_correlativo=0");
        cliente=UUID.randomUUID();
        jdbc.update("insert into cliente(id,tipo_documento,numero_documento,nombre,frecuente,activo,creado_en,actualizado_en) values(?,'RUC','20111111111','Empresa Cliente',false,true,now(),now())",cliente);
        factura=UUID.randomUUID();
        service.crear(new VentaNueva(factura,"FACTURA",cliente,"CONTADO",
                java.util.List.of(new VentaNueva.ItemNuevo(null,"Vidrio","UNIDAD",null,null,
                        new java.math.BigDecimal("10"),"UNITARIO",new java.math.BigDecimal("176.00"),null)),
                null,"CLIENTE",null));
        jdbc.update("update venta set estado='ACEPTADA' where id=?",factura);
    }

    private String cuerpo(UUID id,String motivo,String descripcion,String precio){
        return """
            {"id":"%s","motivo_codigo":"%s","motivo_descripcion":"%s",
             "items":[{"descripcion":"Devolucion","unidad_sunat":"UNIDAD","cantidad":"1",
                       "modo_precio":"UNITARIO","precio_unitario_con_igv":"%s"}]}
            """.formatted(id,motivo,descripcion,precio);
    }

    @Test void postDevuelve201ConLaNotaNumeradaYLosCamposDelContrato() throws Exception {
        UUID id=UUID.randomUUID();
        mvc.perform(post("/api/v1/ventas/{id}/nota-credito",factura)
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo(id,"07","Devolucion de una plancha","380.00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("NOTA_CREDITO_FACTURA"))
                .andExpect(jsonPath("$.serie").value("FN01"))
                .andExpect(jsonPath("$.correlativo").value(1))
                .andExpect(jsonPath("$.estado").value("NUMERADA"))
                .andExpect(jsonPath("$.total").value("380.00"))
                // los tres campos nuevos, en snake_case como dice el contrato
                .andExpect(jsonPath("$.documento_modificado_id").value(factura.toString()))
                .andExpect(jsonPath("$.motivo_codigo").value("07"))
                .andExpect(jsonPath("$.motivo_descripcion").value("Devolucion de una plancha"))
                // el cliente se hereda, no se manda
                .andExpect(jsonPath("$.cliente.numero_documento").value("20111111111"));
    }

    @Test void reenviarElMismoCuerpoDevuelve200YNoOtroCorrelativo() throws Exception {
        UUID id=UUID.randomUUID();
        String json=cuerpo(id,"07","Devolucion","380.00");
        mvc.perform(post("/api/v1/ventas/{id}/nota-credito",factura).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/ventas/{id}/nota-credito",factura).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correlativo").value(1));
    }

    /// El contrato declara **422** para las reglas de negocio, no 400: los datos vienen bien
    /// formados, lo que no se cumple es una regla.
    @Test void unaReglaDeNegocioDevuelve422ConProblemJson() throws Exception {
        mvc.perform(post("/api/v1/ventas/{id}/nota-credito",factura)
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo(UUID.randomUUID(),"01","De mas","9999.00")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.codigo").value("REGLA_NEGOCIO"));
    }

    @Test void sobreUnComprobanteInexistenteDevuelve404() throws Exception {
        mvc.perform(post("/api/v1/ventas/{id}/nota-credito",UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo(UUID.randomUUID(),"07","Devolucion","10.00")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"));
    }

    @Test void unMotivoFueraDelCatalogoDevuelve400() throws Exception {
        mvc.perform(post("/api/v1/ventas/{id}/nota-credito",factura)
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo(UUID.randomUUID(),"04","Descuento global","10.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
    }
}
