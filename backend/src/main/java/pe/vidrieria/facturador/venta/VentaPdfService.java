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
        var encabezados=jdbc.query("select v.id,v.tipo,v.estado,v.serie,v.correlativo,v.fecha_emision,v.op_gravada,v.igv,v.total,v.observacion, " +
                        "c.tipo_documento,c.numero_documento,c.nombre,c.direccion " +
                        "from venta v join cliente c on c.id=v.cliente_id where v.id=?",
                (rs,n)->new Representacion(rs.getString("tipo"),rs.getString("serie"),
                        (Integer)rs.getObject("correlativo"),rs.getObject("fecha_emision",LocalDate.class),rs.getBigDecimal("op_gravada"),
                        rs.getBigDecimal("igv"),rs.getBigDecimal("total"),rs.getString("observacion"),rs.getString("tipo_documento"),
                        rs.getString("numero_documento"),rs.getString("nombre"),rs.getString("direccion")) ,id);
        if (encabezados.isEmpty()) throw new java.util.NoSuchElementException("No se encontró la venta");
        Representacion venta=encabezados.getFirst();
        if (venta.serie()==null || venta.correlativo()==null || venta.fecha()==null)
            throw new ResponseStatusException(HttpStatus.CONFLICT,"La venta aún no tiene número asignado");
        List<Detalle> items=jdbc.query("select descripcion,unidad_sunat,cantidad,precio_unitario_con_igv,importe_con_igv,valor_venta,igv from venta_item where venta_id=? order by id",
                (rs,n)->new Detalle(rs.getString(1),rs.getString(2),rs.getBigDecimal(3),rs.getBigDecimal(4),rs.getBigDecimal(5),rs.getBigDecimal(6),rs.getBigDecimal(7)),id);
        String digest=digestValorResumen(id);
        return representar(venta,items,formato,digest);
    }

    public byte[] representar(Representacion venta,List<Detalle> items,String formato,String digest) {
        String qr=contenidoQr(new DatosQr(rucEmisor,venta.tipo().equals("FACTURA")?"01":"03",venta.serie(),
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
        List<String> lines=new ArrayList<>();
        add(lines,razonSocial); add(lines,nombreComercial); add(lines,"RUC "+campo(rucEmisor)); add(lines,direccionEmisor); add(lines,ubigeo);
        add(lines,v.tipo().equals("FACTURA")?"FACTURA ELECTRÓNICA":"BOLETA DE VENTA ELECTRÓNICA");
        add(lines,"Nro. "+v.serie()+"-"+String.format(java.util.Locale.ROOT,"%08d",v.correlativo()));
        add(lines,"Fecha de emisión: "+v.fecha()); add(lines,"Moneda: PEN");
        add(lines,"Cliente: "+v.nombreCliente());
        if(v.numeroDocumento()!=null) add(lines,etiquetaDocumento(v.tipoDocumento())+": "+v.numeroDocumento());
        if(v.direccionCliente()!=null && !v.direccionCliente().isBlank()) add(lines,"Dirección: "+v.direccionCliente());
        add(lines,""); add(lines,"DETALLE");
        for(Detalle item:items) {
            add(lines,item.descripcion());
            add(lines,item.cantidad().stripTrailingZeros().toPlainString()+" "+unidad(item.unidad())+" x S/ "+formatoUnitario(item.precio())+
                    " = S/ "+formato(item.importe()));
        }
        add(lines,""); add(lines,"Op. gravada: S/ "+formato(v.opGravada())); add(lines,"IGV: S/ "+formato(v.igv()));
        add(lines,"IMPORTE TOTAL: S/ "+formato(v.total()));
        if(v.observacion()!=null && !v.observacion().isBlank()) { add(lines,""); add(lines,v.observacion()); }
        add(lines,""); add(lines,v.tipo().equals("FACTURA")?"Representación impresa de la factura electrónica":"Representación impresa de la boleta de venta electrónica");

        int qrSize=ticket?Math.max(64,Math.min(100,(int)(width-2*margin))):150;
        float height=ticket?Math.max(260,(lines.size()+4)*leading+qrSize+2*margin+20):PDRectangle.A4.getHeight();
        try(PDDocument doc=new PDDocument(); ByteArrayOutputStream output=new ByteArrayOutputStream()) {
            PDRectangle pageSize=ticket?new PDRectangle(width,height):PDRectangle.A4;
            float y=height-margin-font;
            PDPage page=new PDPage(pageSize); doc.addPage(page);
            PDPageContentStream content=new PDPageContentStream(doc,page);
            for(String raw:lines) for(String line:wrap(raw,width-2*margin,font)) {
                if(!ticket && y<margin+qrSize+leading) { content.close(); page=new PDPage(pageSize);doc.addPage(page);content=new PDPageContentStream(doc,page);y=height-margin-font; }
                content.beginText();content.setFont(line.startsWith("FACTURA")||line.startsWith("BOLETA")||line.startsWith("Nro. ")||line.equals("DETALLE")?BOLD:REGULAR,font);
                content.newLineAtOffset(margin,y);content.showText(line);content.endText();y-=leading;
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
    private static String etiquetaDocumento(String tipo) { return switch(tipo) { case "RUC"->"RUC";case "DNI"->"DNI";case "CE"->"CE";default->"Documento";}; }
    private static String unidad(String unidad) { return unidad==null||unidad.equals("UNIDAD")?"":unidad; }
    private static String campo(String value) { return value==null?"":value; }
    private static String formato(BigDecimal value) { return value==null?"":value.setScale(2,java.math.RoundingMode.HALF_UP).toPlainString(); }
    private static String formatoUnitario(BigDecimal value) { return value==null?"":value.stripTrailingZeros().toPlainString(); }
    private static void add(List<String> lines,String value) { if(value!=null&&!value.isBlank()) lines.add(value); }

    public record DatosQr(String ruc,String tipoComprobante,String serie,String numero,BigDecimal igv,BigDecimal total,
                   LocalDate fecha,String tipoDocumentoAdquirente,String numeroDocumentoAdquirente,String valorResumen) { }
    public record Representacion(String tipo,String serie,Integer correlativo,LocalDate fecha,BigDecimal opGravada,
            BigDecimal igv,BigDecimal total,String observacion,String tipoDocumento,String numeroDocumento,String nombreCliente,String direccionCliente) { }
    public record Detalle(String descripcion,String unidad,BigDecimal cantidad,BigDecimal precio,BigDecimal importe,BigDecimal valorVenta,BigDecimal igv) { }
}
