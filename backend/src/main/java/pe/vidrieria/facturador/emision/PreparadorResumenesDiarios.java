package pe.vidrieria.facturador.emision;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "facturador.emision-adapter", havingValue = "sunat")
public class PreparadorResumenesDiarios {
    private final JdbcTemplate jdbc;
    private final GeneradorXmlSunat generador;
    private final FirmadorXmlSunat firmador;
    private final String ruc;
    private final String razonSocial;

    public PreparadorResumenesDiarios(JdbcTemplate jdbc, GeneradorXmlSunat generador, FirmadorXmlSunat firmador,
            @Value("${facturador.sunat-ruc}") String ruc,
            @Value("${facturador.sunat-razon-social:}") String razonSocial) {
        this.jdbc=jdbc; this.generador=generador; this.firmador=firmador; this.ruc=ruc; this.razonSocial=razonSocial;
    }

    /** Encola los días aún sin resumen, respetando la ventana de siete días y 500 por RC. */
    @Transactional
    public int preparar() {
        if (ruc == null || ruc.isBlank() || razonSocial == null || razonSocial.isBlank())
            throw new IllegalStateException("Configure SUNAT_RUC y SUNAT_RAZON_SOCIAL para emitir resúmenes");
        List<BoletaFila> pendientes = jdbc.query("select v.id,v.fecha_emision,v.serie,v.correlativo,v.op_gravada,v.igv,v.total, " +
                "c.tipo_documento,c.numero_documento,c.nombre from venta v join cliente c on c.id=v.cliente_id " +
                "where v.tipo='BOLETA' and v.estado='NUMERADA' and v.fecha_emision between current_date-7 and current_date " +
                "and not exists(select 1 from resumen_diario_venta rv where rv.venta_id=v.id) order by v.fecha_emision,v.correlativo",
                (rs,n)->new BoletaFila(rs.getObject("id",UUID.class),rs.getObject("fecha_emision",LocalDate.class),
                        new GeneradorXmlSunat.Boleta(rs.getObject("fecha_emision",LocalDate.class),rs.getString("serie"),
                                rs.getInt("correlativo"),rs.getString("tipo_documento"),rs.getString("numero_documento"),rs.getString("nombre"),
                                rs.getBigDecimal("op_gravada"),rs.getBigDecimal("igv"),rs.getBigDecimal("total"))));
        Map<LocalDate,List<BoletaFila>> porFecha = new LinkedHashMap<>();
        pendientes.forEach(b->porFecha.computeIfAbsent(b.fecha(),d->new ArrayList<>()).add(b));
        int creados=0;
        for (var dia : porFecha.entrySet()) {
            jdbc.query("select pg_advisory_xact_lock(hashtext(?))",rs->{},"resumen-"+dia.getKey());
            int correlativo=jdbc.queryForObject("select coalesce(max(correlativo),0)+1 from resumen_diario where fecha_emision=?",Integer.class,dia.getKey());
            var entrada=new GeneradorXmlSunat.ResumenDiario(ruc,razonSocial,dia.getKey(),correlativo,
                    dia.getValue().stream().map(BoletaFila::boleta).toList());
            for (var bloque:generador.resumenes(entrada)) {
                UUID id=UUID.randomUUID(); String archivo=ruc+"-RC-"+dia.getKey().toString().replace("-","")+"-"+bloque.correlativo()+".xml";
                byte[] firmado=firmador.firmar(bloque.xmlFirmado());
                jdbc.update("insert into resumen_diario(id,fecha_emision,correlativo,estado,nombre_archivo,xml_firmado) values(?,?,?,'POR_ENVIAR',?,?)",
                        id,dia.getKey(),bloque.correlativo(),archivo,firmado);
                for (var fila:dia.getValue()) if (bloque.correlativosBoleta().contains(fila.boleta().correlativo()))
                    jdbc.update("insert into resumen_diario_venta(resumen_id,venta_id) values(?,?)",id,fila.id());
                creados++;
            }
        }
        return creados;
    }
    private record BoletaFila(UUID id,LocalDate fecha,GeneradorXmlSunat.Boleta boleta) { }
}
