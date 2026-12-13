package pe.vidrieria.facturador.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties={"facturador.jwt-secret=tests-secret-that-is-longer-than-32-bytes","facturador.admin-password=temporal-test-password"})
@Testcontainers(disabledWithoutDocker=true)
class ConcurrenciaNumeracionTest {
    @Container static final PostgreSQLContainer POSTGRES=new PostgreSQLContainer("postgres:17").withDatabaseName("facturador").withUsername("facturador").withPassword("facturador");
    @DynamicPropertySource static void db(DynamicPropertyRegistry r){r.add("spring.datasource.url",POSTGRES::getJdbcUrl);r.add("spring.datasource.username",POSTGRES::getUsername);r.add("spring.datasource.password",POSTGRES::getPassword);}
    @Autowired VentaService service; @Autowired JdbcTemplate jdbc;
    private UUID cliente;
    @BeforeEach void preparar(){jdbc.execute("TRUNCATE venta_item,cuota,venta,cliente RESTART IDENTITY CASCADE");jdbc.update("update serie set ultimo_correlativo=0");cliente=UUID.randomUUID();jdbc.update("insert into cliente(id,tipo_documento,numero_documento,nombre,frecuente,activo,creado_en,actualizado_en) values(?,?,?,?,false,true,now(),now())",cliente,"DNI","12345678","Cliente concurrencia");}
    @Test void nHilosMismaSerieNoDejanHuecosNiDuplicados() throws Exception {
        int n=24; var pool=Executors.newFixedThreadPool(n); var inicio=new CountDownLatch(1); var fin=new ArrayList<Future<Integer>>();
        for(int i=0;i<n;i++){UUID id=UUID.randomUUID();fin.add(pool.submit(()->{inicio.await();return (Integer)service.crear(venta(id)).get("correlativo");}));}
        inicio.countDown(); var numeros=new ArrayList<Integer>();for(var f:fin)numeros.add(f.get(60,TimeUnit.SECONDS));pool.shutdown();
        Collections.sort(numeros); for(int i=0;i<n;i++)assertEquals(i+1,numeros.get(i));
        assertEquals(n,jdbc.queryForObject("select count(*) from venta where serie='B001'",Integer.class));
        assertEquals(n,jdbc.queryForObject("select count(distinct correlativo) from venta where serie='B001'",Integer.class));
    }
    @Test void reintentoConMismoIdNoConsumeOtroCorrelativo(){UUID id=UUID.randomUUID();var body=venta(id);var primero=service.crear(body);var segundo=service.crear(body);assertEquals(primero.get("correlativo"),segundo.get("correlativo"));assertEquals(1,jdbc.queryForObject("select ultimo_correlativo from serie where serie='B001'",Integer.class));}
    @Test void vistaPreviaYAltaCompartenElMismoCalculo(){var body=venta(UUID.randomUUID());var previa=service.vistaPrevia(body);var alta=service.crear(body);assertEquals(previa.get("op_gravada"),alta.get("op_gravada"));assertEquals(previa.get("igv"),alta.get("igv"));assertEquals(previa.get("total"),alta.get("total"));}
    @Test void mismoIdConContenidoDistintoProduceConflicto(){UUID id=UUID.randomUUID();service.crear(venta(id));var otro=venta(id);var diferente=new VentaNueva(id,otro.tipo(),cliente,otro.formaPago(),List.of(new VentaNueva.ItemNuevo(null,"Vidrio distinto","UNIDAD",null,null,new BigDecimal("1"),"UNITARIO",new BigDecimal("11.00"),null)),null,"CLIENTE",null);org.junit.jupiter.api.Assertions.assertThrows(pe.vidrieria.facturador.comun.ConflictoException.class,()->service.crear(diferente));}
    private VentaNueva venta(UUID id){return new VentaNueva(id,"BOLETA",cliente,"CONTADO",List.of(new VentaNueva.ItemNuevo(null,"Vidrio", "UNIDAD",null,null,new BigDecimal("1"),"UNITARIO",new BigDecimal("10.00"),null)),null,"CLIENTE",null);}
}
