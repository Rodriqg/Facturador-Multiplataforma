package pe.vidrieria.facturador.emision;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Prepara XML firmado duradero y procesa facturas numeradas fuera de los requests. */
@Component
@ConditionalOnProperty(name = "facturador.emision-adapter", havingValue = "sunat")
public class EmisionFacturasWorker {
    private static final org.slf4j.Logger log=org.slf4j.LoggerFactory.getLogger(EmisionFacturasWorker.class);
    private final JdbcTemplate jdbc;
    private final GeneradorXmlSunat generador;
    private final FirmadorXmlSunat firmador;
    private final EmisionPort emision;
    private final EmisionDocumentoService envioDocumento;
    private final String ruc, razonSocial;

    public EmisionFacturasWorker(JdbcTemplate jdbc, GeneradorXmlSunat generador, FirmadorXmlSunat firmador, EmisionPort emision, EmisionDocumentoService envioDocumento,
            @Value("${facturador.sunat-ruc}") String ruc, @Value("${facturador.sunat-razon-social:}") String razonSocial) {
        this.jdbc=jdbc; this.generador=generador; this.firmador=firmador; this.emision=emision; this.envioDocumento=envioDocumento; this.ruc=ruc; this.razonSocial=razonSocial;
    }

    @Scheduled(fixedDelayString="${SUNAT_EMISION_POLLER_MS:30000}")
    public void procesar() {
        // Preparar y enviar son dos trabajos distintos. Si preparar revienta, lo
        // que ya estaba firmado y en cola tiene que salir igual: antes la
        // excepción subía desde acá y el bucle de abajo no llegaba a correr, así
        // que una sola venta con un importe raro dejaba a todas las demás sin
        // enviarse, y desde afuera parecía que SUNAT no contestaba.
        try { prepararDocumentos(); }
        catch(RuntimeException e) { log.error("No se pudieron preparar documentos nuevos; se sigue con los que ya estaban en cola",e); }
        List<DocumentoPersistido> pendientes=jdbc.query("select d.venta_id,d.nombre_archivo,d.xml_firmado,d.estado,v.serie,v.correlativo " +
                "from emision_documento d join venta v on v.id=d.venta_id where d.estado in ('POR_ENVIAR','CONSULTANDO') " +
                "and (d.siguiente_intento is null or d.siguiente_intento<=now()) order by v.fecha_emision,v.correlativo limit 20",
                (rs,n)->new DocumentoPersistido(rs.getObject(1,UUID.class),rs.getString(2),rs.getBytes(3),rs.getString(4),rs.getString(5),rs.getInt(6)));
        for (var d:pendientes) procesar(d);
    }

    @Transactional
    public void prepararDocumentos() {
        if (ruc==null || ruc.isBlank() || razonSocial==null || razonSocial.isBlank())
            throw new IllegalStateException("Configure SUNAT_RUC y SUNAT_RAZON_SOCIAL para emitir facturas");
        // Las notas de crédito viajan por el MISMO circuito individual que las facturas
        // (contrato v0.4.0): un solo camino, incluidas las que modifican una boleta.
        var ids=jdbc.query("select v.id from venta v where v.tipo in ('FACTURA','NOTA_CREDITO_BOLETA','NOTA_CREDITO_FACTURA') " +
                "and v.estado='NUMERADA' " +
                "and not exists(select 1 from emision_documento d where d.venta_id=v.id) order by v.fecha_emision,v.correlativo limit 20",
                (rs,n)->rs.getObject(1,UUID.class));
        for(UUID id:ids) {
            // Cada venta se prepara sola. Una que no cuadra no puede arrastrar a
            // las que sí: quedan sin documento y se reintentan en la vuelta
            // siguiente, pero las buenas salen hoy.
            try { preparar(id); }
            catch(RuntimeException e) { log.error("No se pudo preparar el documento {} para SUNAT: {}",id,e.getMessage()); }
        }
    }

    private void preparar(UUID id) {
        var cab=jdbc.queryForMap("select v.tipo,v.serie,v.correlativo,v.fecha_emision,v.motivo_codigo,v.motivo_descripcion,v.documento_modificado_id, " +
                "c.tipo_documento,c.numero_documento,c.nombre from venta v join cliente c on c.id=v.cliente_id where v.id=?",id);
        List<GeneradorXmlSunat.Item> items=jdbc.query("select descripcion,unidad_sunat,cantidad,valor_unitario,valor_venta,igv,importe_con_igv from venta_item where venta_id=? order by id",
                (rs,n)->new GeneradorXmlSunat.Item(rs.getString(1),rs.getString(2),rs.getBigDecimal(3),rs.getBigDecimal(4),rs.getBigDecimal(5),rs.getBigDecimal(6),rs.getBigDecimal(7)),id);
        int correlativo=((Number)cab.get("correlativo")).intValue(); String serie=(String)cab.get("serie");
        String tipo=(String)cab.get("tipo");
        var fecha=((java.sql.Date)cab.get("fecha_emision")).toLocalDate();
        boolean esNota=tipo.startsWith("NOTA_CREDITO_");
        byte[] sinFirmar;
        if (esNota) {
            // El documento modificado ya tiene número: se lee de la base, no se recalcula.
            var modificado=jdbc.queryForMap("select tipo,serie,correlativo from venta where id=?",cab.get("documento_modificado_id"));
            String serieNumero=modificado.get("serie")+"-"+((Number)modificado.get("correlativo")).intValue();
            sinFirmar=generador.notaCredito(new GeneradorXmlSunat.NotaCredito(ruc,razonSocial,serie,correlativo,fecha,
                    (String)cab.get("tipo_documento"),(String)cab.get("numero_documento"),(String)cab.get("nombre"),
                    serieNumero,codigoCatalogo01((String)modificado.get("tipo")),
                    (String)cab.get("motivo_codigo"),(String)cab.get("motivo_descripcion"),items));
        } else {
            sinFirmar=generador.factura(new GeneradorXmlSunat.Factura(ruc,razonSocial,serie,correlativo,fecha,
                    (String)cab.get("tipo_documento"),(String)cab.get("numero_documento"),(String)cab.get("nombre"),items));
        }
        // SUNAT valida el NOMBRE del archivo: RUC-tipo-serie-correlativo.xml, con el tipo del
        // catálogo 01. Una nota es 07, no 01. Con el tipo equivocado el envío se rechaza antes
        // de que nadie mire el contenido.
        String nombre=ruc+"-"+codigoCatalogo01(tipo)+"-"+serie+"-"+correlativo+".xml";
        jdbc.update("insert into emision_documento(venta_id,nombre_archivo,xml_firmado,estado) values(?,?,?,'POR_ENVIAR')",id,nombre,firmador.firmar(sinFirmar));
    }

    /** Catálogo 01 de SUNAT. Las dos notas de crédito comparten el `07`. */
    static String codigoCatalogo01(String tipoDelContrato) {
        return switch (tipoDelContrato) {
            case "FACTURA" -> "01";
            case "BOLETA" -> "03";
            case "NOTA_CREDITO_BOLETA", "NOTA_CREDITO_FACTURA" -> "07";
            default -> throw new IllegalArgumentException("Tipo sin código del catálogo 01: " + tipoDelContrato);
        };
    }

    private void procesar(DocumentoPersistido d) {
        var documento=new EmisionPort.Documento(d.ventaId(),d.nombreArchivo(),d.xml());
        try {
            EmisionPort.Respuesta respuesta;
            if (d.estado().equals("CONSULTANDO")) {
                respuesta=consultarCdrSinTumbarElReenvio(documento);
                if (respuesta==null) respuesta=emision.enviarFactura(documento);
            } else respuesta=envioDocumento.enviar(documento);
            String estado=estado(respuesta);
            guardar(d.ventaId(),estado,respuesta,d.xml());
        } catch (EmisionTimeoutException timeout) {
            // SunatDirectoAdapter envuelve CUALQUIER excepción como timeout, así
            // que acá adentro puede venir un SOAP fault, una credencial mala o un
            // XML inválido. Sin registrar la causa, el documento se reintenta para
            // siempre y desde afuera no hay forma de saber qué pasó.
            log.warn("Envío de {} sin respuesta útil; se reintentará. Causa: {}",d.nombreArchivo(),
                    timeout.getCause()==null?timeout.getMessage():timeout.getCause().toString(),timeout);
            try {
                var cdr=emision.consultarCdrDocumento(documento);
                if (cdr!=null) { guardar(d.ventaId(),estado(cdr),cdr,d.xml()); return; }
            } catch (RuntimeException consultaFallida) { /* se mantiene CONSULTANDO y se reintenta la consulta antes del próximo envío */ }
            jdbc.update("update emision_documento set estado='CONSULTANDO',intentos=intentos+1,siguiente_intento=now()+interval '2 minutes',actualizado_en=now() where venta_id=?",d.ventaId());
        } catch (RuntimeException fallo) {
            jdbc.update("update emision_documento set estado='POR_ENVIAR',intentos=intentos+1,siguiente_intento=now()+interval '5 minutes',respuesta_mensaje=?,actualizado_en=now() where venta_id=?",
                    fallo.getMessage(),d.ventaId());
        }
    }

    /// Un documento en CONSULTANDO se consultaba antes de reenviarlo, y si la
    /// consulta reventaba la excepción subía: el reenvío de la línea siguiente
    /// nunca corría y el documento volvía a CONSULTANDO. Con el CDR fuera de
    /// servicio —en el beta de SUNAT no existe— eso es un bucle infinito del que
    /// no se sale: cinco facturas quedaron así, sin CDR y sin informar, mientras
    /// corría el plazo de 3 días. Una consulta que falla es "no sé", no "no
    /// sigas": se reenvía el mismo archivo firmado, que es el mismo comprobante.
    private EmisionPort.Respuesta consultarCdrSinTumbarElReenvio(EmisionPort.Documento documento) {
        try { return emision.consultarCdrDocumento(documento); }
        catch (RuntimeException noSePudoConsultar) {
            log.warn("No se pudo consultar el CDR de {}; se reenvía el mismo archivo firmado. Causa: {}",
                    documento.nombreArchivo(),noSePudoConsultar.toString());
            return null;
        }
    }

    private String estado(EmisionPort.Respuesta r) {
        if(r.aceptado()) return "ACEPTADA";
        try { int code=Integer.parseInt(r.codigo()); if(code>=2000 && code<4000) return "RECHAZADA"; }
        catch(RuntimeException ignored) { }
        return "CONSULTANDO";
    }
    private void guardar(UUID id,String estado,EmisionPort.Respuesta r,byte[] xml) {
        String hash;
        try { hash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(xml)); }
        catch(java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
        jdbc.update("update emision_documento set estado=?,cdr=coalesce(?,cdr),respuesta_codigo=?,respuesta_mensaje=?,hash=?,enviado_en=coalesce(enviado_en,now()),intentos=intentos+1,siguiente_intento=case when ? in ('ACEPTADA','RECHAZADA') then null else now()+interval '1 minute' end,actualizado_en=now() where venta_id=?",
                estado,r.cdr(),r.codigo(),r.mensaje(),hash,estado,id);
        if(estado.equals("ACEPTADA")||estado.equals("RECHAZADA")) jdbc.update("update venta set estado=?,actualizado_en=now() where id=?",estado,id);
    }
    private record DocumentoPersistido(UUID ventaId,String nombreArchivo,byte[] xml,String estado,String serie,int correlativo) { }
}
