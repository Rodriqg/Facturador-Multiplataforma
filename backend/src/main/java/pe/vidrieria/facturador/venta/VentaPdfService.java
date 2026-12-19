package pe.vidrieria.facturador.venta;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class VentaPdfService {
    private static final PDType1Font REGULAR = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private final JdbcTemplate jdbc;
    private final String rucEmisor, razonSocial, nombreComercial, direccionEmisor, ubigeo;

    public VentaPdfService(JdbcTemplate jdbc,
            @Value("${facturador.sunat-ruc:}") String rucEmisor,
            @Value("${facturador.sunat-razon-social:}") String razonSocial,
            @Value("${facturador.sunat-nombre-comercial:}") String nombreComercial,
            @Value("${facturador.sunat-direccion:}") String direccionEmisor,
            @Value("${facturador.sunat-ubigeo:}") String ubigeo) {
        this.jdbc=jdbc; this.rucEmisor=rucEmisor; this.razonSocial=razonSocial;
        this.nombreComercial=nombreComercial; this.direccionEmisor=direccionEmisor; this.ubigeo=ubigeo;
    }

    public byte[] generar(UUID id, String formato) {
        if (!List.of("A4", "TICKET_80", "TICKET_58").contains(formato))
            throw new IllegalArgumentException("Formato PDF inválido");
        // El `left join` trae el comprobante que la nota modifica. Es `left` y no `join` a
        // secas porque para una boleta o una factura `documento_modificado_id` es null y el
        // join duro dejaría sin PDF a todo lo que no sea una nota.
        var encabezados=jdbc.query("select v.id,v.tipo,v.estado,v.serie,v.correlativo,v.fecha_emision,v.op_gravada,v.igv,v.total,v.observacion, " +
                        "v.motivo_codigo,v.motivo_descripcion, m.tipo as mod_tipo, m.serie as mod_serie, m.correlativo as mod_correlativo, " +
                        "c.tipo_documento,c.numero_documento,c.nombre,c.direccion " +
                        "from venta v join cliente c on c.id=v.cliente_id " +
                        "left join venta m on m.id=v.documento_modificado_id where v.id=?",
                (rs,n)->new Representacion(rs.getString("tipo"),rs.getString("serie"),
                        (Integer)rs.getObject("correlativo"),rs.getObject("fecha_emision",LocalDate.class),rs.getBigDecimal("op_gravada"),
                        rs.getBigDecimal("igv"),rs.getBigDecimal("total"),rs.getString("observacion"),rs.getString("tipo_documento"),
                        rs.getString("numero_documento"),rs.getString("nombre"),rs.getString("direccion"),
                        numeroDocumento(rs.getString("mod_serie"),(Integer)rs.getObject("mod_correlativo")),
                        rs.getString("mod_tipo"),rs.getString("motivo_codigo"),rs.getString("motivo_descripcion")) ,id);
        if (encabezados.isEmpty()) throw new java.util.NoSuchElementException("No se encontró la venta");
        Representacion venta=encabezados.getFirst();
        if (venta.serie()==null || venta.correlativo()==null || venta.fecha()==null)
            throw new ResponseStatusException(HttpStatus.CONFLICT,"La venta aún no tiene número asignado");
        List<Detalle> items=jdbc.query("select descripcion,unidad_sunat,cantidad,precio_unitario_con_igv,importe_con_igv,valor_venta,igv,ancho_cm,alto_cm from venta_item where venta_id=? order by id",
                (rs,n)->new Detalle(rs.getString(1),rs.getString(2),rs.getBigDecimal(3),rs.getBigDecimal(4),rs.getBigDecimal(5),rs.getBigDecimal(6),rs.getBigDecimal(7),
                        rs.getBigDecimal(8),rs.getBigDecimal(9)),id);
        String digest=digestValorResumen(id);
        return representar(venta,items,formato,digest);
    }

    public byte[] representar(Representacion venta,List<Detalle> items,String formato,String digest) {
        String qr=contenidoQr(new DatosQr(rucEmisor,pe.vidrieria.facturador.comun.Catalogo01.codigo(venta.tipo()),venta.serie(),
                String.valueOf(venta.correlativo()),venta.igv(),venta.total(),venta.fecha(),codigoDocumento(venta.tipoDocumento()),
                venta.numeroDocumento(),digest));
        return render(venta,items,formato,qr);
    }

    public static String contenidoQr(DatosQr d) {
        return String.join("|",campo(d.ruc()),campo(d.tipoComprobante()),campo(d.serie()),campo(d.numero()),
                formato(d.igv()),formato(d.total()),d.fecha()==null?"":d.fecha().toString(),campo(d.tipoDocumentoAdquirente()),
                campo(d.numeroDocumentoAdquirente()),campo(d.valorResumen()))+"|";
    }

    private byte[] render(Representacion v,List<Detalle> items,String formato,String qr) {
        boolean ticket=!formato.equals("A4");
        float width=formato.equals("TICKET_58")?164.41f:formato.equals("TICKET_80")?226.77f:PDRectangle.A4.getWidth();
        float margin=ticket?10:42, font=ticket?8:10, leading=ticket?11:15;
        float util=width-2*margin, borde=margin+util;
        List<Linea> lineas=new ArrayList<>();
        String denominacion=pe.vidrieria.facturador.comun.Catalogo01.denominacion(v.tipo());
        String numero=numeroDocumento(v.serie(),v.correlativo());
        // En A4 los datos del documento van en un recuadro aparte, a la derecha,
        // como en los ejemplos de SUNAT. El bloque del emisor ocupa la columna
        // izquierda, así que se le acorta el ancho para que no corra por debajo.
        float anchoCaja=ticket?0:170, utilEmisor=ticket?util:util-anchoCaja-12;
        texto(lineas,nombreComercial,margin,utilEmisor,font,true);
        texto(lineas,razonSocial,margin,utilEmisor,font,true);
        texto(lineas,direccionEmisor,margin,utilEmisor,font,false);
        texto(lineas,ubigeo,margin,utilEmisor,font,false);
        if(ticket) {
            texto(lineas,"RUC "+campo(rucEmisor),margin,util,font,false);
            lineas.add(new Linea(List.of()));
            texto(lineas,denominacion,margin,util,font,true);
            texto(lineas,"Nro. "+numero,margin,util,font,true);
        } else while(lineas.size()<5) lineas.add(new Linea(List.of()));
        lineas.add(new Linea(List.of(),true));
        texto(lineas,"Fecha de emisión: "+v.fecha(),margin,util,font,false);
        texto(lineas,"Moneda: PEN",margin,util,font,false);
        // El anexo pide "apellidos y nombres" para una persona y "denominación o
        // razón social" para una empresa: no es el mismo dato con otro nombre.
        texto(lineas,etiquetaNombre(v.tipoDocumento())+": "+v.nombreCliente(),margin,util,font,false);
        if(v.numeroDocumento()!=null) texto(lineas,etiquetaDocumento(v.tipoDocumento())+": "+v.numeroDocumento(),margin,util,font,false);
        if(v.direccionCliente()!=null && !v.direccionCliente().isBlank()) texto(lineas,"Dirección: "+v.direccionCliente(),margin,util,font,false);
        // Lo que convierte esto en una nota de crédito válida y no en una boleta con otro
        // título. El Anexo N.º 3 de la R.S. 318-2017 los pide en la impresa:
        //   campo 31 — serie y número del documento que modifica
        //   campo 32 — tipo de ese documento, y ojo: "en la representación impresa debe
        //              sustituirse el código de tipo de documento por la denominación de
        //              éste", o sea "FACTURA ELECTRÓNICA", NUNCA el `01` del catálogo
        //   campo 11 — motivo o sustento, "campo lleno"
        if(v.esNota()) {
            lineas.add(new Linea(List.of(),true));
            texto(lineas,"Documento que modifica: "+pe.vidrieria.facturador.comun.Catalogo01.denominacion(v.modificadoTipo())+" "+v.modificadoNumero(),margin,util,font,true);
            texto(lineas,"Motivo: "+motivoCatalogo09(v.motivoCodigo()),margin,util,font,false);
            if(v.motivoDescripcion()!=null && !v.motivoDescripcion().isBlank())
                texto(lineas,"Sustento: "+v.motivoDescripcion(),margin,util,font,false);
        }
        lineas.add(new Linea(List.of(),true));
        if(ticket) detalleTicket(lineas,items,margin,borde,util,font); else detalleA4(lineas,items,margin,borde,font);
        lineas.add(new Linea(List.of()));
        texto(lineas,"Op. gravada: S/ "+formato(v.opGravada()),margin,util,font,false);
        texto(lineas,"IGV: S/ "+formato(v.igv()),margin,util,font,false);
        texto(lineas,"IMPORTE TOTAL: S/ "+formato(v.total()),margin,util,font,true);
        if(v.observacion()!=null && !v.observacion().isBlank()) { lineas.add(new Linea(List.of())); texto(lineas,v.observacion(),margin,util,font,false); }
        lineas.add(new Linea(List.of()));
        texto(lineas,"Representación impresa de la "+denominacion.toLowerCase(java.util.Locale.ROOT),margin,util,font,false);

        int qrSize=ticket?Math.max(64,Math.min(100,(int)(width-2*margin))):150;
        float height=ticket?Math.max(260,(lineas.size()+1)*leading+qrSize+2*margin+15):PDRectangle.A4.getHeight();
        try(PDDocument doc=new PDDocument(); ByteArrayOutputStream output=new ByteArrayOutputStream()) {
            PDRectangle pageSize=ticket?new PDRectangle(width,height):PDRectangle.A4;
            float y=height-margin-font;
            PDPage page=new PDPage(pageSize); doc.addPage(page);
            PDPageContentStream content=new PDPageContentStream(doc,page);
            if(!ticket) recuadroDocumento(content,borde-180,height-margin-CAJA_ALTO,180,font,campo(rucEmisor),denominacion,numero);
            for(Linea linea:lineas) {
                if(!ticket && y<margin+qrSize+leading) { content.close(); page=new PDPage(pageSize);doc.addPage(page);content=new PDPageContentStream(doc,page);y=height-margin-font; }
                if(linea.regla()) {
                    content.setLineWidth(0.5f); content.moveTo(margin,y+font*0.9f); content.lineTo(borde,y+font*0.9f); content.stroke();
                }
                for(Celda celda:linea.celdas()) {
                    PDType1Font tipografia=celda.negrita()?BOLD:REGULAR;
                    float x=celda.derecha()?celda.x()-ancho(celda.texto(),tipografia,font):celda.x();
                    content.beginText();content.setFont(tipografia,font);
                    content.newLineAtOffset(x,y);content.showText(celda.texto());content.endText();
                }
                y-=leading;
            }
            if(!ticket && y<margin+qrSize+leading) { content.close();page=new PDPage(pageSize);doc.addPage(page);content=new PDPageContentStream(doc,page);y=height-margin-font; }
            BufferedImage qrImage=qrImage(qr,qrSize);
            var image=LosslessFactory.createFromImage(doc,qrImage);
            float qrY=ticket?margin+15:Math.max(margin,y-qrSize-leading);
            content.drawImage(image,(width-qrSize)/2,qrY,qrSize,qrSize);
            content.close();
            doc.save(output); return output.toByteArray();
        } catch(Exception e) { throw new IllegalStateException("No se pudo generar el PDF del comprobante",e); }
    }

    /// En A4 el detalle es una tabla: cantidad, unidad, descripción y los dos
    /// importes alineados a la derecha. Antes cada ítem salía como una frase
    /// corrida ("3 METRO x S/ 92 = S/ 276.00"), imposible de leer en columna.
    private void detalleA4(List<Linea> lineas,List<Detalle> items,float margin,float borde,float font) {
        float colCantidad=margin, colUnidad=margin+44, colDescripcion=margin+82;
        float colUnitario=borde-86, anchoDescripcion=colUnitario-colDescripcion-12;
        lineas.add(new Linea(List.of(new Celda("CANT.",colCantidad,false,true),new Celda("UM",colUnidad,false,true),
                new Celda("DESCRIPCIÓN",colDescripcion,false,true),new Celda("P. UNIT.",colUnitario,true,true),
                new Celda("TOTAL",borde,true,true))));
        for(Detalle item:items) {
            List<String> partes=wrap(descripcion(item),anchoDescripcion,font);
            for(int i=0;i<partes.size();i++) {
                List<Celda> celdas=new ArrayList<>();
                celdas.add(new Celda(partes.get(i),colDescripcion,false,false));
                if(i==0) {
                    celdas.add(new Celda(entero(item.cantidad()),colCantidad,false,false));
                    celdas.add(new Celda(unidad(item.unidad()),colUnidad,false,false));
                    celdas.add(new Celda(importe(item.precio()),colUnitario,true,false));
                    celdas.add(new Celda(formato(item.importe()),borde,true,false));
                }
                lineas.add(new Linea(List.copyOf(celdas)));
            }
        }
    }

    /// En 58 mm no entran cuatro columnas, así que el ítem ocupa dos líneas:
    /// la descripción arriba y "cantidad x precio" con el importe a la derecha.
    private void detalleTicket(List<Linea> lineas,List<Detalle> items,float margin,float borde,float util,float font) {
        texto(lineas,"DETALLE",margin,util,font,true);
        for(Detalle item:items) {
            texto(lineas,descripcion(item),margin,util,font,false);
            String izquierda=entero(item.cantidad())+" "+unidadTicket(item.unidad())+" x "+importe(item.precio());
            lineas.add(new Linea(List.of(new Celda(izquierda.replace("  "," "),margin,false,false),
                    new Celda(formato(item.importe()),borde,true,false))));
        }
    }

    private void texto(List<Linea> lineas,String valor,float x,float ancho,float font,boolean negrita) {
        if(valor==null||valor.isBlank()) return;
        for(String parte:wrap(valor,ancho,font)) lineas.add(new Linea(List.of(new Celda(parte,x,false,negrita))));
    }

    private static float ancho(String texto,PDType1Font tipografia,float font) {
        try { return tipografia.getStringWidth(texto)*font/1000; }
        catch(Exception e) { throw new IllegalStateException(e); }
    }

    /// La medida del vidrio es lo que identifica la pieza para el cliente: sin
    /// ella, tres cortes distintos del mismo vidrio salen con el mismo texto.
    private static String descripcion(Detalle item) {
        if(item.anchoCm()==null||item.altoCm()==null) return item.descripcion();
        return item.descripcion()+" ("+entero(item.anchoCm())+" x "+entero(item.altoCm())+" cm)";
    }

    private String digestValorResumen(UUID id) {
        var xmls=jdbc.query("select xml_firmado from emision_documento where venta_id=?",(rs,n)->rs.getBytes(1),id);
        if(xmls.isEmpty()) return "";
        return valorResumen(xmls.getFirst());
    }

    public static String valorResumen(byte[] xmlFirmado) {
        try {
            var factory=javax.xml.parsers.DocumentBuilderFactory.newInstance(); factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
            var document=factory.newDocumentBuilder().parse(new java.io.ByteArrayInputStream(xmlFirmado));
            var digest=document.getElementsByTagNameNS("*","DigestValue");
            return digest.getLength()==0?"":digest.item(0).getTextContent().trim();
        } catch(Exception e) { throw new IllegalStateException("No se pudo leer el valor resumen del XML firmado",e); }
    }

    private BufferedImage qrImage(String text,int size) throws Exception {
        Map<EncodeHintType,Object> hints=new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET,StandardCharsets.UTF_8.name());hints.put(EncodeHintType.ERROR_CORRECTION,ErrorCorrectionLevel.Q);
        hints.put(EncodeHintType.MARGIN,4);
        var matrix=new QRCodeWriter().encode(text,BarcodeFormat.QR_CODE,size,size,hints);
        BufferedImage image=new BufferedImage(matrix.getWidth(),matrix.getHeight(),BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<matrix.getHeight();y++) for(int x=0;x<matrix.getWidth();x++) image.setRGB(x,y,matrix.get(x,y)?0xFF000000:0xFFFFFFFF);
        return image;
    }

    private List<String> wrap(String text,float maxWidth,float size) {
        if(text.isEmpty()) return List.of("");
        List<String> result=new ArrayList<>();StringBuilder line=new StringBuilder();
        for(String word:text.split(" ")) {
            String candidate=line.isEmpty()?word:line+" "+word;
            try { if(!line.isEmpty() && REGULAR.getStringWidth(candidate)*size/1000>maxWidth) { result.add(line.toString());line=new StringBuilder(word); }
                else line=new StringBuilder(candidate); }
            catch(Exception e) { throw new IllegalStateException(e); }
        }
        if(!line.isEmpty()) result.add(line.toString());return result;
    }
    private static String codigoDocumento(String tipo) { return switch(tipo) { case "RUC"->"6";case "DNI"->"1";case "CE"->"4";default->"0";}; }
    private static String etiquetaNombre(String tipo) {
        return "RUC".equals(tipo)?"Razón social":"Señor(es)";
    }
    private static String etiquetaDocumento(String tipo) { return switch(tipo) { case "RUC"->"RUC";case "DNI"->"DNI";case "CE"->"CE";default->"Documento";}; }
    private static String unidad(String unidad) {
        if(unidad==null) return "UND";
        return switch(unidad) { case "METRO"->"MTR"; case "SERVICIO"->"SERV"; default->"UND"; };
    }
    /// En el ticket la unidad se calla cuando es la de siempre: "6 UND x
    /// 153.00" no agrega nada, y peor, "6 MTR" se lee como seis metros cuando
    /// en realidad son seis cortes. Solo se imprime si de verdad cambia algo.
    private static String unidadTicket(String unidad) {
        return unidad==null||unidad.equals("UNIDAD")||unidad.equals("SERVICIO")?"":unidad(unidad);
    }
    private static String entero(BigDecimal value) { return value==null?"":value.stripTrailingZeros().toPlainString(); }
    /// El precio unitario puede llevar más de dos decimales, pero nunca menos:
    /// "S/ 92" en una columna de importes se lee como un precio a medio escribir.
    private static String importe(BigDecimal value) {
        if(value==null) return "";
        BigDecimal limpio=value.stripTrailingZeros();
        return limpio.setScale(Math.max(2,limpio.scale()),java.math.RoundingMode.HALF_UP).toPlainString();
    }
    private static String campo(String value) { return value==null?"":value; }
    private static String formato(BigDecimal value) { return value==null?"":value.setScale(2,java.math.RoundingMode.HALF_UP).toPlainString(); }
    private static void add(List<String> lines,String value) { if(value!=null&&!value.isBlank()) lines.add(value); }

    /// Los seis motivos del catálogo N.º 09 que el facturador emite. Se imprime la
    /// denominación y el código entre paréntesis: el cliente entiende el texto y el contador
    /// necesita el código.
    static String motivoCatalogo09(String codigo) {
        String nombre=switch(codigo==null?"":codigo) {
            case "01" -> "Anulación de la operación";
            case "02" -> "Anulación por error en el RUC";
            case "03" -> "Corrección por error en la descripción";
            case "06" -> "Devolución total";
            case "07" -> "Devolución por ítem";
            case "09" -> "Disminución en el valor";
            default -> null;
        };
        if(nombre==null) throw new IllegalArgumentException("Motivo fuera del catálogo 09: "+codigo);
        return nombre+" ("+codigo+")";
    }

    /// `FN01-00000001`, el formato con el que la numeración va impresa y en el bloque del
    /// documento modificado. Devuelve null si el comprobante todavía no tiene número, que es
    /// el caso del `left join` cuando no hay documento modificado.
    static String numeroDocumento(String serie,Integer correlativo) {
        if(serie==null || correlativo==null) return null;
        return serie+"-"+String.format(java.util.Locale.ROOT,"%08d",correlativo);
    }

    public record DatosQr(String ruc,String tipoComprobante,String serie,String numero,BigDecimal igv,BigDecimal total,
                   LocalDate fecha,String tipoDocumentoAdquirente,String numeroDocumentoAdquirente,String valorResumen) { }
    public record Representacion(String tipo,String serie,Integer correlativo,LocalDate fecha,BigDecimal opGravada,
            BigDecimal igv,BigDecimal total,String observacion,String tipoDocumento,String numeroDocumento,String nombreCliente,String direccionCliente,
            String modificadoNumero,String modificadoTipo,String motivoCodigo,String motivoDescripcion) {
        /// Para una boleta o una factura, que no modifican nada. Existe para no obligar a
        /// cada llamador a pasar cuatro `null` que no significan nada en su caso.
        public Representacion(String tipo,String serie,Integer correlativo,LocalDate fecha,BigDecimal opGravada,
                BigDecimal igv,BigDecimal total,String observacion,String tipoDocumento,String numeroDocumento,
                String nombreCliente,String direccionCliente) {
            this(tipo,serie,correlativo,fecha,opGravada,igv,total,observacion,tipoDocumento,numeroDocumento,
                    nombreCliente,direccionCliente,null,null,null,null);
        }
        public boolean esNota() { return tipo!=null && tipo.startsWith("NOTA_CREDITO_"); }
    }
    public record Detalle(String descripcion,String unidad,BigDecimal cantidad,BigDecimal precio,BigDecimal importe,BigDecimal valorVenta,BigDecimal igv,
            BigDecimal anchoCm,BigDecimal altoCm) {
        public Detalle(String descripcion,String unidad,BigDecimal cantidad,BigDecimal precio,BigDecimal importe,BigDecimal valorVenta,BigDecimal igv) {
            this(descripcion,unidad,cantidad,precio,importe,valorVenta,igv,null,null);
        }
    }

    /// Una celda dibujada en una posición fija. `derecha` alinea el borde
    /// derecho del texto en `x`, que es lo que hace que los importes queden en
    /// columna y no corridos según el largo de la descripción.
    /// Los datos del documento van encerrados, arriba a la derecha, que es como
    /// los muestran los ejemplos de SUNAT: así se leen de un vistazo sin
    /// confundirse con los datos de la vidriería que están al lado.
    private static final float CAJA_ALTO=52, CAJA_FILA=14, CAJA_AIRE=5;
    private void recuadroDocumento(PDPageContentStream c,float x,float y,float w,float font,
            String ruc,String denominacion,String numero) throws java.io.IOException {
        c.setLineWidth(1f); c.addRect(x,y,w,CAJA_ALTO); c.stroke();
        float centro=x+w/2, fila=y+CAJA_ALTO-CAJA_AIRE-font;
        centrado(c,denominacion,centro,fila,font-1,BOLD);
        centrado(c,"RUC: "+ruc,centro,fila-CAJA_FILA,font,BOLD);
        centrado(c,numero,centro,fila-2*CAJA_FILA,font,BOLD);
    }
    private static void centrado(PDPageContentStream c,String texto,float centro,float y,float font,PDType1Font tipo) throws java.io.IOException {
        if(texto==null||texto.isBlank()) return;
        c.beginText(); c.setFont(tipo,font);
        c.newLineAtOffset(centro-ancho(texto,tipo,font)/2,y); c.showText(texto); c.endText();
    }
    private record Celda(String texto,float x,boolean derecha,boolean negrita) { }
    private record Linea(List<Celda> celdas,boolean regla) {
        Linea(List<Celda> celdas) { this(celdas,false); }
    }
}
