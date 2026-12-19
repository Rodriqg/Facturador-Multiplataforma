package pe.vidrieria.facturador.venta;

import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.NoSuchElementException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import org.springframework.transaction.annotation.Transactional;
import pe.vidrieria.facturador.comun.ConflictoException;
import pe.vidrieria.facturador.comun.ReglaNegocioException;
import pe.vidrieria.facturador.cliente.TipoDocumento;

@Service
public class VentaService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final java.math.BigDecimal igv;
    private final String cuenta;
    public VentaService(JdbcTemplate jdbc, ObjectMapper mapper, @Value("${facturador.igv-porcentaje}") java.math.BigDecimal igv,
                        @Value("${facturador.cuenta-detraccion}") String cuenta) {
        this.jdbc = jdbc; this.mapper=mapper; this.igv = igv; this.cuenta = cuenta;
    }
    public Map<String,Object> vistaPrevia(VentaNueva v) { return calcular(v, false); }
    @Transactional
    public Map<String,Object> crear(VentaNueva v) {
        jdbc.query("select pg_advisory_xact_lock(hashtext(?))",rs -> { },v.id().toString());
        Map<String,Object> previa = calcular(v, true);
        String hash=hash(v);
        var existente = jdbc.query("select contenido_hash from venta where id=?", (rs,n) -> rs.getString(1), v.id());
        if (!existente.isEmpty()) {
            if (!existente.getFirst().equals(hash))
                throw new ConflictoException("El id de venta ya existe con otro contenido");
            var existenteVenta=obtener(v.id());existenteVenta.put("_creado",false);return existenteVenta;
        }
        validar(v, previa);
        String estado = "COTIZACION", serie = "C001"; Integer correlativo = null; LocalDate fecha = null;
        if (!"COTIZACION".equals(v.tipo())) {
            var s = jdbc.queryForMap("select serie, ultimo_correlativo from serie where tipo_comprobante=? for update", v.tipo());
            serie = (String)s.get("serie"); correlativo = ((Number)s.get("ultimo_correlativo")).intValue() + 1;
            jdbc.update("update serie set ultimo_correlativo=? where serie=?", correlativo, serie);
            estado = "NUMERADA"; fecha = LocalDate.now();
        }
        String observacion = v.observacion();
        if ("FACTURA".equals(v.tipo()) && cuenta != null && !cuenta.isBlank())
            observacion = (observacion == null || observacion.isBlank() ? "" : observacion + " ") + "CTA. DETRACC: " + cuenta;
        OffsetDateTime ahora = OffsetDateTime.now();
        jdbc.update("insert into venta(id,tipo,estado,serie,correlativo,cliente_id,fecha_emision,forma_pago,usar_direccion,op_gravada,igv,total,observacion,contenido_hash,creado_en,actualizado_en) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                v.id(),v.tipo(),estado,serie,correlativo,v.clienteId(),fecha,v.formaPago(),v.usarDireccion(),decimal(previa.get("op_gravada")),decimal(previa.get("igv")),decimal(previa.get("total")),observacion,hash,ahora,ahora);
        @SuppressWarnings("unchecked") List<Map<String,Object>> items=(List<Map<String,Object>>)previa.get("items");
        for (int i=0;i<v.items().size();i++) {
            var in=v.items().get(i); var it=items.get(i);
            jdbc.update("insert into venta_item(venta_id,producto_id,descripcion,unidad_sunat,ancho_cm,alto_cm,cantidad,modo_precio,precio_unitario_con_igv,valor_unitario,importe_con_igv,valor_venta,igv) values(?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    v.id(),in.productoId(),in.descripcion(),in.unidadSunat()==null?"UNIDAD":in.unidadSunat(),in.anchoCm(),in.altoCm(),in.cantidad(),in.modoPrecio(),decimal(it.get("precio_unitario_con_igv")),decimal(it.get("valor_unitario")),decimal(it.get("importe_con_igv")),decimal(it.get("valor_venta")),decimal(it.get("igv")));
        }
        if (v.cuotas()!=null) for(var q:v.cuotas()) jdbc.update("insert into cuota(venta_id,numero,monto,fecha_vencimiento) values(?,?,?,?)",v.id(),q.numero(),q.monto(),q.fechaVencimiento());
        var registrada=obtener(v.id());registrada.put("_creado",true);return registrada;
    }
    /// Emite una nota de crédito sobre `documentoModificadoId`. Crea un comprobante
    /// **nuevo** (serie y correlativo propios, cola de envío propia); el original no se
    /// toca. Contrato: `modelo-datos.md` v0.4.0, sección "Notas de crédito".
    ///
    /// El orden importa: **todo se valida antes de numerar**. Si el tope se pasa, el
    /// correlativo de la serie no se consume. Con la validación después, el rollback de
    /// la transacción también lo devolvería, pero dejarlo explícito hace que el test lo
    /// pueda comprobar leyendo `serie.ultimo_correlativo` sin depender del rollback.
    @Transactional
    public Map<String,Object> crearNotaCredito(UUID documentoModificadoId, NotaCreditoNueva nota) {
        if (nota == null || nota.id() == null) throw new IllegalArgumentException("La nota de crédito necesita un id");
        if (nota.items() == null || nota.items().isEmpty()) throw new IllegalArgumentException("La nota de crédito debe tener al menos un ítem");
        if (!NotaCreditoNueva.MOTIVOS.contains(nota.motivoCodigo()))
            throw new IllegalArgumentException("Motivo fuera del catálogo 09 implementado: " + nota.motivoCodigo());
        if (nota.motivoDescripcion() == null || nota.motivoDescripcion().isBlank())
            throw new IllegalArgumentException("La nota de crédito necesita el motivo que sustenta su emisión");
        // El motivo es el único texto libre que termina adentro del XML, así que se valida acá
        // y no más adelante. Dos razones concretas:
        //
        // 1. `]]>` CIERRA EL CDATA del `cbc:Description` y el XML sale malformado. Y no falla
        //    en el request: falla en el worker, que loguea y sigue. La nota queda numerada,
        //    sin documento de emisión, reintentándose cada vuelta para siempre y sin llegar
        //    nunca a SUNAT. Es el modo de falla de E20: un comprobante trabado en silencio con
        //    el plazo legal corriendo. Comprobado con una sonda contra `notaCredito`.
        // 2. Pasados los 250 caracteres pega contra el VARCHAR(250) y sale como
        //    DataIntegrityViolationException, o sea **409 "El dato ya está registrado"**, que
        //    para un campo largo es directamente mentira.
        //
        // Lo demás aguanta: acentos, comillas, `&` y hasta texto que parece XML viajan bien
        // dentro del CDATA, y la corrección del catálogo 09 le pega igual al elemento correcto.
        String motivo = nota.motivoDescripcion().trim();
        if (motivo.length() > 250)
            throw new IllegalArgumentException("El motivo no puede pasar de 250 caracteres; vinieron " + motivo.length());
        if (motivo.contains("]]>"))
            throw new IllegalArgumentException("El motivo no puede contener la secuencia ]]>");

        // DOS cerrojos, y los dos hacen falta.
        //
        // El del id de la nota es el de `crear`: dos reintentos de la app con el mismo id no
        // se pisan. El del DOCUMENTO MODIFICADO es el que protege el tope acumulado: sin él,
        // dos notas distintas sobre la misma factura toman cerrojos distintos, las dos leen
        // `acreditado` antes de que la otra inserte, las dos pasan la validación y entre las
        // dos se pasan del total. El `for update` de la serie no alcanza: serializa el
        // numerado, que pasa DESPUÉS de validar el tope.
        //
        // Se toman en orden fijo (nota, documento) en los dos caminos posibles, así que no
        // hay forma de armar un abrazo mortal entre dos emisiones simultáneas.
        jdbc.query("select pg_advisory_xact_lock(hashtext(?))", rs -> { }, nota.id().toString());
        jdbc.query("select pg_advisory_xact_lock(hashtext(?))", rs -> { }, "nota-sobre-" + documentoModificadoId);

        var modificado = jdbc.query("select tipo,estado,total,cliente_id,serie,correlativo,usar_direccion from venta where id=?",
                (rs,n) -> Map.of("tipo",rs.getString(1),"estado",rs.getString(2),"total",rs.getBigDecimal(3),
                        "cliente_id",rs.getObject(4,UUID.class),"serie",rs.getString(5)==null?"":rs.getString(5),
                        "correlativo",rs.getObject(6)==null?0:((Number)rs.getObject(6)).intValue(),
                        "usar_direccion",rs.getString(7)==null?"CLIENTE":rs.getString(7)), documentoModificadoId);
        if (modificado.isEmpty()) throw new NoSuchElementException("No se encontró el comprobante que se quiere corregir");
        var doc = modificado.getFirst();
        String tipoModificado = (String)doc.get("tipo");
        String estadoModificado = (String)doc.get("estado");

        if (!List.of("BOLETA","FACTURA").contains(tipoModificado))
            throw new ReglaNegocioException("Solo se puede emitir una nota de crédito sobre una boleta o una factura, no sobre " + tipoModificado);
        // Art. 22.1: sobre una factura, exige CDR aceptada. Sobre una boleta no hay esa
        // exigencia, pero tiene que estar numerada (si está en PENDIENTE todavía no existe
        // para SUNAT) y no puede estar rechazada: esa se reemplaza con un comprobante
        // nuevo, no se corrige.
        if ("FACTURA".equals(tipoModificado) && !"ACEPTADA".equals(estadoModificado))
            throw new ReglaNegocioException("La factura tiene que estar ACEPTADA por SUNAT para corregirla con una nota de crédito; está " + estadoModificado);
        if ("BOLETA".equals(tipoModificado) && !List.of("NUMERADA","ENVIADA","ACEPTADA","OBSERVADA").contains(estadoModificado))
            throw new ReglaNegocioException("La boleta está " + estadoModificado + " y no admite una nota de crédito");

        String tipoNota = "FACTURA".equals(tipoModificado) ? "NOTA_CREDITO_FACTURA" : "NOTA_CREDITO_BOLETA";
        UUID clienteHeredado = (UUID)doc.get("cliente_id");

        var sinteticaParaCalcular = new VentaNueva(nota.id(), tipoNota, clienteHeredado, "CONTADO",
                nota.items(), List.of(), (String)doc.get("usar_direccion"), nota.observacion());
        String hash = hash(sinteticaParaCalcular);
        var existente = jdbc.query("select contenido_hash from venta where id=?", (rs,n) -> rs.getString(1), nota.id());
        if (!existente.isEmpty()) {
            if (!existente.getFirst().equals(hash))
                throw new ConflictoException("El id de la nota de crédito ya existe con otro contenido");
            var yaEstaba = obtener(nota.id()); yaEstaba.put("_creado", false); return yaEstaba;
        }

        Map<String,Object> previa = calcular(sinteticaParaCalcular, true);
        var total = decimal(previa.get("total"));
        if (total.signum() <= 0) throw new IllegalArgumentException("El total de la nota de crédito debe ser mayor que cero");

        // El tope es ACUMULADO: no alcanza con que esta nota no supere al original, tienen
        // que no superarlo todas juntas. Si no, dos notas de 1000 sobre una factura de 1760
        // pasan de a una y devuelven 240 de más.
        var acreditado = jdbc.queryForObject(
                "select coalesce(sum(total),0) from venta where documento_modificado_id=? and estado<>'RECHAZADA'",
                java.math.BigDecimal.class, documentoModificadoId);
        var totalModificado = (java.math.BigDecimal)doc.get("total");
        if (acreditado.add(total).compareTo(totalModificado) > 0)
            throw new ReglaNegocioException("La nota excede lo que queda por acreditar del comprobante: ya se acreditaron "
                    + acreditado.toPlainString() + " de " + totalModificado.toPlainString()
                    + " y esta nota suma " + total.toPlainString());

        // Recién acá se numera: todo lo de arriba ya pasó.
        var s = jdbc.queryForMap("select serie, ultimo_correlativo from serie where tipo_comprobante=? for update", tipoNota);
        String serie = (String)s.get("serie");
        int correlativo = ((Number)s.get("ultimo_correlativo")).intValue() + 1;
        jdbc.update("update serie set ultimo_correlativo=? where serie=?", correlativo, serie);

        OffsetDateTime ahora = OffsetDateTime.now();
        jdbc.update("insert into venta(id,tipo,estado,serie,correlativo,cliente_id,fecha_emision,forma_pago,usar_direccion," +
                "op_gravada,igv,total,observacion,documento_modificado_id,motivo_codigo,motivo_descripcion,contenido_hash,creado_en,actualizado_en) " +
                "values(?,?,'NUMERADA',?,?,?,?,'CONTADO',?,?,?,?,?,?,?,?,?,?,?)",
                nota.id(), tipoNota, serie, correlativo, clienteHeredado, LocalDate.now(), doc.get("usar_direccion"),
                decimal(previa.get("op_gravada")), decimal(previa.get("igv")), total, nota.observacion(),
                documentoModificadoId, nota.motivoCodigo(), motivo, hash, ahora, ahora);
        @SuppressWarnings("unchecked") List<Map<String,Object>> items=(List<Map<String,Object>>)previa.get("items");
        for (int i=0;i<nota.items().size();i++) {
            var in=nota.items().get(i); var it=items.get(i);
            jdbc.update("insert into venta_item(venta_id,producto_id,descripcion,unidad_sunat,ancho_cm,alto_cm,cantidad,modo_precio,precio_unitario_con_igv,valor_unitario,importe_con_igv,valor_venta,igv) values(?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    nota.id(),in.productoId(),in.descripcion(),in.unidadSunat()==null?"UNIDAD":in.unidadSunat(),in.anchoCm(),in.altoCm(),in.cantidad(),in.modoPrecio(),decimal(it.get("precio_unitario_con_igv")),decimal(it.get("valor_unitario")),decimal(it.get("importe_con_igv")),decimal(it.get("valor_venta")),decimal(it.get("igv")));
        }
        var registrada=obtener(nota.id()); registrada.put("_creado",true); return registrada;
    }

    private String hash(VentaNueva v) {
        try { byte[] b=java.security.MessageDigest.getInstance("SHA-256").digest(mapper.writeValueAsBytes(v)); return java.util.HexFormat.of().formatHex(b); }
        catch(Exception e) { throw new IllegalStateException("No se pudo verificar el contenido de la venta",e); }
    }
    private java.math.BigDecimal decimal(Object value) { return new java.math.BigDecimal(value.toString()); }
    private Map<String,Object> calcular(VentaNueva v, boolean validar) {
        if (v==null || v.items()==null || v.items().isEmpty()) throw new IllegalArgumentException("La venta debe tener al menos un ítem");
        var items = v.items().stream().map(x -> {
            if(x.cantidad()==null || x.cantidad().signum()<=0) throw new IllegalArgumentException("La cantidad debe ser mayor que cero");
            var c=CalculadoraVenta.calcular(x.cantidad(),x.modoPrecio(),x.precioUnitarioConIgv(),x.importeConIgv(),igv);
            var m=new java.util.LinkedHashMap<String,Object>();m.put("producto_id",x.productoId());m.put("descripcion",x.descripcion());m.put("unidad_sunat",x.unidadSunat()==null?"UNIDAD":x.unidadSunat());m.put("ancho_cm",x.anchoCm()==null?null:x.anchoCm().toPlainString());m.put("alto_cm",x.altoCm()==null?null:x.altoCm().toPlainString());m.put("cantidad",x.cantidad().stripTrailingZeros().toPlainString());m.put("modo_precio",x.modoPrecio());m.put("precio_unitario_con_igv",c.precio().setScale(6).toPlainString());m.put("valor_unitario",c.valorUnitario().setScale(10).toPlainString());m.put("importe_con_igv",c.importe().toPlainString());m.put("valor_venta",c.valorVenta().toPlainString());m.put("igv",c.igv().toPlainString());return m;
        }).toList();
        var totals=CalculadoraVenta.total(v.items().stream().map(x->CalculadoraVenta.calcular(x.cantidad(),x.modoPrecio(),x.precioUnitarioConIgv(),x.importeConIgv(),igv)).toList());
        var result=new java.util.LinkedHashMap<String,Object>();
        result.put("id",v.id());result.put("tipo",v.tipo());result.put("estado","COTIZACION".equals(v.tipo())?"COTIZACION":"PENDIENTE");
        result.put("serie","COTIZACION".equals(v.tipo())?"C001":null);result.put("correlativo",null);result.put("fecha_emision",null);
        result.put("cliente",jdbc.queryForMap("select id,tipo_documento,numero_documento,nombre,direccion,frecuente,telefono,correo,activo,creado_en,actualizado_en from cliente where id=?",v.clienteId()));
        result.put("forma_pago",v.formaPago());result.put("items",items);result.put("cuotas",v.cuotas()==null?List.of():v.cuotas());result.put("usar_direccion",v.usarDireccion());
        result.put("op_gravada",totals.opGravada().toPlainString());result.put("igv",totals.igv().toPlainString());result.put("total",totals.total().toPlainString());
        result.put("observacion",v.observacion());result.put("sunat",null);result.put("origen_cotizacion_id",null);
        result.put("creado_en",OffsetDateTime.now());result.put("actualizado_en",OffsetDateTime.now());return result;
    }
    private void validar(VentaNueva v, Map<String,Object> prev) {
        if (!List.of("COTIZACION","BOLETA","FACTURA").contains(v.tipo())) throw new IllegalArgumentException("Tipo de venta inválido");
        var clientes=jdbc.query("select tipo_documento, nombre, numero_documento, direccion from cliente where id=? and activo=true",(rs,n)->Map.of("tipo",rs.getString(1),"nombre",rs.getString(2),"doc",rs.getString(3)==null?"":rs.getString(3),"direccion",rs.getString(4)==null?"":rs.getString(4)),v.clienteId());
        if(clientes.isEmpty()) throw new NoSuchElementException("No se encontró un cliente activo");
        if("FACTURA".equals(v.tipo()) && !"RUC".equals(clientes.getFirst().get("tipo"))) throw new IllegalArgumentException("FACTURA_REQUIERE_RUC");
        if("CREDITO".equals(v.formaPago())) {
            if(v.cuotas()==null || v.cuotas().isEmpty()) throw new IllegalArgumentException("El crédito requiere cuotas");
            var sum=v.cuotas().stream().map(VentaNueva.CuotaNueva::monto).reduce(java.math.BigDecimal.ZERO,java.math.BigDecimal::add).setScale(2);
            if(sum.compareTo(decimal(prev.get("total")))!=0) throw new IllegalArgumentException("Las cuotas deben sumar el total");
        }
    }
    public Map<String,Object> obtener(java.util.UUID id) {
        var rows=jdbc.query("select * from venta where id=?",(rs,n)->{
            var m=new java.util.LinkedHashMap<String,Object>();
            m.put("id",rs.getObject("id"));m.put("tipo",rs.getString("tipo"));m.put("estado",rs.getString("estado"));
            m.put("serie",rs.getString("serie"));m.put("correlativo",rs.getObject("correlativo"));m.put("cliente_id",rs.getObject("cliente_id"));
            m.put("fecha_emision",rs.getDate("fecha_emision")==null?null:rs.getDate("fecha_emision").toLocalDate());m.put("forma_pago",rs.getString("forma_pago"));
            m.put("op_gravada",rs.getBigDecimal("op_gravada").toPlainString());m.put("igv",rs.getBigDecimal("igv").toPlainString());m.put("total",rs.getBigDecimal("total").toPlainString());m.put("observacion",rs.getString("observacion"));
            m.put("documento_modificado_id",rs.getObject("documento_modificado_id"));m.put("motivo_codigo",rs.getString("motivo_codigo"));m.put("motivo_descripcion",rs.getString("motivo_descripcion"));return m;
        },id);
        if(rows.isEmpty()) throw new NoSuchElementException("No se encontró la venta");
        Map<String,Object> venta=rows.getFirst(); Object clienteId=venta.remove("cliente_id");
        venta.put("cliente",jdbc.queryForMap("select id,tipo_documento,numero_documento,nombre,direccion,frecuente,telefono,correo,activo,creado_en,actualizado_en from cliente where id=?",clienteId));
        venta.put("items",jdbc.query("select producto_id,descripcion,unidad_sunat,ancho_cm,alto_cm,cantidad,modo_precio,precio_unitario_con_igv,valor_unitario,importe_con_igv,valor_venta,igv from venta_item where venta_id=? order by id",(rs,n)->{
            var m=new java.util.LinkedHashMap<String,Object>();m.put("producto_id",rs.getObject(1));m.put("descripcion",rs.getString(2));m.put("unidad_sunat",rs.getString(3));m.put("ancho_cm",rs.getBigDecimal(4));m.put("alto_cm",rs.getBigDecimal(5));m.put("cantidad",rs.getBigDecimal(6).stripTrailingZeros().toPlainString());m.put("modo_precio",rs.getString(7));m.put("precio_unitario_con_igv",rs.getBigDecimal(8).setScale(6).toPlainString());m.put("valor_unitario",rs.getBigDecimal(9).setScale(10).toPlainString());m.put("importe_con_igv",rs.getBigDecimal(10).toPlainString());m.put("valor_venta",rs.getBigDecimal(11).toPlainString());m.put("igv",rs.getBigDecimal(12).toPlainString());return m;
        },id));
        venta.put("cuotas",jdbc.query("select numero,monto,fecha_vencimiento,pagada_en from cuota where venta_id=? order by numero",(rs,n)->{var m=new java.util.LinkedHashMap<String,Object>();m.put("numero",rs.getInt(1));m.put("monto",rs.getBigDecimal(2).toPlainString());m.put("fecha_vencimiento",rs.getDate(3).toLocalDate());m.put("pagada_en",rs.getObject(4));return m;},id));
        venta.put("usar_direccion",jdbc.queryForObject("select usar_direccion from venta where id=?",String.class,id));
        venta.put("sunat",sunat(id)); venta.put("origen_cotizacion_id",jdbc.queryForObject("select origen_cotizacion_id from venta where id=?",UUID.class,id));
        venta.put("creado_en",jdbc.queryForObject("select creado_en from venta where id=?",java.time.OffsetDateTime.class,id));
        venta.put("actualizado_en",jdbc.queryForObject("select actualizado_en from venta where id=?",java.time.OffsetDateTime.class,id));
        return venta;
    }
    private Map<String,Object> sunat(UUID ventaId) {
        var respuestas=jdbc.query("select respuesta_codigo,respuesta_mensaje,hash,enviado_en,estado from emision_documento where venta_id=? " +
                "union all select r.respuesta_codigo,r.respuesta_mensaje,null::varchar,r.enviado_en,r.estado from resumen_diario r " +
                "join resumen_diario_venta rv on rv.resumen_id=r.id where rv.venta_id=? order by enviado_en desc nulls last limit 1",
                (rs,n)->{var m=new java.util.LinkedHashMap<String,Object>();m.put("codigo",rs.getString(1));m.put("mensaje",rs.getString(2));m.put("hash",rs.getString(3));m.put("enviado_en",rs.getObject(4));m.put("estado",rs.getString(5));return m;},ventaId,ventaId);
        return respuestas.isEmpty()?null:respuestas.getFirst();
    }
    @Transactional public Map<String,Object> convertir(UUID origenId, UUID nuevoId, String tipo, UUID clienteId) {
        var origen=jdbc.query("select cliente_id,forma_pago,usar_direccion,observacion,estado from venta where id=? and tipo='COTIZACION'",(rs,n)->new Object[]{rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5)},origenId);
        if(origen.isEmpty()) throw new NoSuchElementException("No se encontró la cotización");
        if(!List.of("BOLETA","FACTURA").contains(tipo)) throw new IllegalArgumentException("La cotización solo se convierte en boleta o factura");
        var o=origen.getFirst(); UUID cliente=clienteId==null?(UUID)o[0]:clienteId;
        var items=jdbc.query("select producto_id,descripcion,unidad_sunat,ancho_cm,alto_cm,cantidad,modo_precio,precio_unitario_con_igv,importe_con_igv from venta_item where venta_id=? order by id",(rs,n)->new VentaNueva.ItemNuevo(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),rs.getBigDecimal(4),rs.getBigDecimal(5),rs.getBigDecimal(6),rs.getString(7),rs.getBigDecimal(8),rs.getBigDecimal(9)),origenId);
        var nueva=new VentaNueva(nuevoId,tipo,cliente,(String)o[1],items,List.of(),(String)o[2],(String)o[3]);
        var res=crear(nueva); jdbc.update("update venta set origen_cotizacion_id=? where id=?",origenId,nuevoId); return obtener(nuevoId);
    }
}
