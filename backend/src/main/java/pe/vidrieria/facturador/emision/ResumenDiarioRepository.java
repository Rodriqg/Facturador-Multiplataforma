package pe.vidrieria.facturador.emision;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public class ResumenDiarioRepository {
    static final int MAX_INTENTOS = 8;
    private final JdbcTemplate jdbc;
    public ResumenDiarioRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /** Reclama una fila por vez y deja vencimiento para recuperar el trabajo tras reinicio/crash. */
    @Transactional
    public List<Trabajo> reclamarVencidos() {
        var rows = jdbc.query("select id, estado, ticket, nombre_archivo, xml_firmado from resumen_diario " +
                        "where estado in ('POR_ENVIAR','ENVIADO','CONSULTANDO') and (siguiente_consulta is null or siguiente_consulta<=now()) " +
                        "order by fecha_emision, correlativo for update skip locked limit 20",
                (rs,n) -> new Trabajo(rs.getObject("id", UUID.class), rs.getString("estado"), rs.getString("ticket"),
                        rs.getString("nombre_archivo"), rs.getBytes("xml_firmado")));
        OffsetDateTime lease = OffsetDateTime.now().plusMinutes(2);
        for (Trabajo row : rows) jdbc.update("update resumen_diario set estado=?, siguiente_consulta=?, actualizado_en=now() where id=?",
                row.estado().equals("POR_ENVIAR") ? "POR_ENVIAR" : "CONSULTANDO", lease, row.id());
        return rows;
    }

    public void enviado(UUID id, String ticket, EmisionPort.Respuesta r) {
        jdbc.update("update resumen_diario set estado=case when intentos+1>=? then 'REQUIERE_ATENCION' else 'ENVIADO' end, ticket=?, respuesta_codigo=?, respuesta_mensaje=?, cdr=?, enviado_en=now(), intentos=intentos+1, siguiente_consulta=case when intentos+1>=? then null else now()+((least(32,power(2,intentos))::int)::text||' minutes')::interval end, actualizado_en=now() where id=?",
                MAX_INTENTOS, ticket, r.codigo(), r.mensaje(), r.cdr(), MAX_INTENTOS, id);
    }

    public void resultado(UUID id, String estado, EmisionPort.Respuesta r) {
        boolean terminal = estado.equals("ACEPTADA") || estado.equals("RECHAZADA") || estado.equals("REQUIERE_ATENCION");
        jdbc.update("update resumen_diario set estado=case when ? or intentos+1>=? then case when ? then ? else 'REQUIERE_ATENCION' end else ? end, respuesta_codigo=?, respuesta_mensaje=?, cdr=coalesce(?,cdr), intentos=intentos+1, siguiente_consulta=case when ? or intentos+1>=? then null else now()+((least(32,power(2,intentos))::int)::text||' minutes')::interval end, actualizado_en=now() where id=?",
                terminal, MAX_INTENTOS, terminal, estado, estado, r.codigo(), r.mensaje(), r.cdr(), terminal, MAX_INTENTOS, id);
        if (estado.equals("ACEPTADA") || estado.equals("RECHAZADA"))
            jdbc.update("update venta set estado=?, actualizado_en=now() where id in (select venta_id from resumen_diario_venta where resumen_id=?)",
                    estado, id);
    }

    public void reintentar(UUID id, boolean yaEnviado) {
        jdbc.update("update resumen_diario set estado=case when intentos+1>=? then 'REQUIERE_ATENCION' else ? end, intentos=intentos+1, siguiente_consulta=case when intentos+1>=? then null else now()+((least(32,power(2,intentos))::int)::text||' minutes')::interval end, actualizado_en=now() where id=?",
                MAX_INTENTOS, yaEnviado ? "ENVIADO" : "POR_ENVIAR", MAX_INTENTOS, id);
    }

    public record Trabajo(UUID id, String estado, String ticket, String nombreArchivo, byte[] xmlFirmado) { }
}
