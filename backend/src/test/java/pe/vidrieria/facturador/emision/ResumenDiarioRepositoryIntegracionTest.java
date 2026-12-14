package pe.vidrieria.facturador.emision;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Testcontainers(disabledWithoutDocker = true)
class ResumenDiarioRepositoryIntegracionTest {
    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17")
            .withDatabaseName("facturador")
            .withUsername("facturador")
            .withPassword("facturador");

    static JdbcTemplate jdbc;
    static ResumenDiarioRepository repository;
    private UUID id;

    @BeforeAll
    static void prepararBase() {
        var dataSource = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("create table resumen_diario (id uuid primary key, fecha_emision date not null default current_date, " +
                "correlativo integer not null default 1, estado varchar(30) not null, ticket varchar(100), " +
                "nombre_archivo varchar(120) not null, xml_firmado bytea not null, siguiente_consulta timestamptz, " +
                "intentos integer not null default 0, actualizado_en timestamptz not null default now())");
        repository = new ResumenDiarioRepository(jdbc);
    }

    @BeforeEach
    void prepararResumen() {
        jdbc.update("delete from resumen_diario");
        id = UUID.randomUUID();
        jdbc.update("insert into resumen_diario(id, estado, ticket, nombre_archivo, xml_firmado, siguiente_consulta) " +
                "values (?, 'POR_ENVIAR', null, 'rc.xml', ?, null)", id, new byte[]{1, 2});
    }

    @Test
    void despuesDelTopePasaAAtencionYDejaDeReclamarse() {
        for (int intento = 0; intento < ResumenDiarioRepository.MAX_INTENTOS; intento++) {
            var trabajos = repository.reclamarVencidos();
            assertEquals(1, trabajos.size(), "El intento " + (intento + 1) + " debe procesarse");
            repository.reintentar(id, false);
            if (intento == 0) assertTrue(segundosHastaConsulta() >= 55 && segundosHastaConsulta() <= 65);
            if (intento == 1) assertTrue(segundosHastaConsulta() >= 115 && segundosHastaConsulta() <= 125);
            if (intento + 1 < ResumenDiarioRepository.MAX_INTENTOS)
                jdbc.update("update resumen_diario set siguiente_consulta=now()-interval '1 second' where id=?", id);
        }

        assertEquals("REQUIERE_ATENCION", jdbc.queryForObject("select estado from resumen_diario where id=?", String.class, id));
        assertEquals(ResumenDiarioRepository.MAX_INTENTOS,
                jdbc.queryForObject("select intentos from resumen_diario where id=?", Integer.class, id));
        assertNull(jdbc.queryForObject("select siguiente_consulta from resumen_diario where id=?", java.time.OffsetDateTime.class, id));
        assertTrue(repository.reclamarVencidos().isEmpty(), "El resumen terminal no debe volver al poller");
    }

    @Test
    void excepcionSunat0100SeReintentaConTopeYDespuesNoSeConsultaMas() {
        jdbc.update("update resumen_diario set estado='ENVIADO',ticket='ticket-0100' where id=?", id);
        EmisionPort sunat=mock(EmisionPort.class);
        var respuesta=new EmisionPort.Respuesta("0100","Excepción SUNAT", "ticket-0100",null,false);
        when(sunat.consultarResumen("ticket-0100")).thenReturn(respuesta);
        var worker=new ResumenTicketWorker(repository,sunat);

        for(int intento=0;intento<ResumenDiarioRepository.MAX_INTENTOS;intento++) {
            worker.procesarPendientes();
            if(intento+1<ResumenDiarioRepository.MAX_INTENTOS)
                jdbc.update("update resumen_diario set siguiente_consulta=now()-interval '1 second' where id=?",id);
        }
        worker.procesarPendientes();

        verify(sunat,times(ResumenDiarioRepository.MAX_INTENTOS)).consultarResumen("ticket-0100");
        assertEquals("REQUIERE_ATENCION",jdbc.queryForObject("select estado from resumen_diario where id=?",String.class,id));
        assertTrue(repository.reclamarVencidos().isEmpty());
    }

    private long segundosHastaConsulta() {
        return jdbc.queryForObject("select (extract(epoch from siguiente_consulta-now()))::bigint from resumen_diario where id=?",Long.class,id);
    }
}
