package pe.vidrieria.facturador.emision;

import io.github.project.openubl.xbuilder.content.catalogs.Catalog1_Invoice;
import io.github.project.openubl.xbuilder.content.catalogs.Catalog6;
import io.github.project.openubl.xbuilder.content.models.common.Cliente;
import io.github.project.openubl.xbuilder.content.models.common.Proveedor;
import io.github.project.openubl.xbuilder.content.models.standard.general.DocumentoVentaDetalle;
import io.github.project.openubl.xbuilder.content.models.standard.general.Invoice;
import io.github.project.openubl.xbuilder.content.models.standard.general.CreditNote;
import io.github.project.openubl.xbuilder.content.models.sunat.resumen.*;
import io.github.project.openubl.xbuilder.content.models.sunat.baja.VoidedDocuments;
import io.github.project.openubl.xbuilder.content.models.sunat.baja.VoidedDocumentsItem;
import io.github.project.openubl.xbuilder.content.catalogs.Catalog1;
import io.github.project.openubl.xbuilder.enricher.ContentEnricher;
import io.github.project.openubl.xbuilder.enricher.config.Defaults;
import io.github.project.openubl.xbuilder.renderer.TemplateProducer;
import io.quarkus.qute.Template;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

/** Construye XML UBL a partir de datos fiscales calculados por el dominio. */
@Component
public class GeneradorXmlSunat {
    private final ContentEnricher enricher = new ContentEnricher(
            Defaults.builder().igvTasa(new BigDecimal("0.18")).build(), LocalDate::now);

    public byte[] factura(Factura entrada) {
        Invoice input = Invoice.builder().tipoComprobante(Catalog1_Invoice.FACTURA.getCode())
                .serie(entrada.serie()).numero(entrada.correlativo()).fechaEmision(entrada.fecha())
                .moneda("PEN").proveedor(Proveedor.builder().ruc(entrada.rucEmisor()).razonSocial(entrada.razonSocialEmisor()).build())
                .cliente(cliente(entrada.tipoDocumentoCliente(), entrada.numeroDocumentoCliente(), entrada.nombreCliente()))
                .tasaIgv(new BigDecimal("0.18"))
                .detalles(entrada.items().stream().map(i -> DocumentoVentaDetalle.builder()
                        .descripcion(i.descripcion()).unidadMedida(codigoUnidad(i.unidadSunat())).cantidad(i.cantidad())
                        .precio(i.valorUnitario()).precioConImpuestos(false).tasaIgv(new BigDecimal("0.18"))
                        .igv(i.igv()).igvBaseImponible(i.valorVenta()).igvTipo("10")
                        // Los importes de la línea van ya redondeados, tal como los guardó el
                        // backend. Si `iscBaseImponible` queda vacío, OpenUBL lo calcula como
                        // cantidad × precio sin redondear, y con eso arma el LineExtensionAmount
                        // de la línea y la base gravada del encabezado: la factura salía con un
                        // centavo de más (334.745… -> 334.75 en vez de 12.71 + 322.03 = 334.74).
                        // Sin ISC (tasa 0), así que no se pinta ningún subtotal de ISC.
                        .iscBaseImponible(i.valorVenta()).isc(BigDecimal.ZERO)
                        .totalImpuestos(i.igv()).build()).toList())
                .build();
        enricher.enrich(input);
        BigDecimal op = entrada.items().stream().map(Item::valorVenta).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal igv = entrada.items().stream().map(Item::igv).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal total = entrada.items().stream().map(Item::importe).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (op.add(igv).compareTo(total) != 0) throw new IllegalArgumentException("Los totales XML no cuadran con los importes de la venta");
        String xml = TemplateProducer.getInstance().getInvoice().data(input).render();
        if (!xml.contains("<cbc:InvoiceTypeCode") || !xml.contains(entrada.serie()+"-"+entrada.correlativo()))
            throw new IllegalStateException("OpenUBL generó una factura incompleta");
        validarTotalesXml(xml,op,igv,total);
        return bytesUtf8(xml);
    }

    /// SUNAT espera en `DiscrepancyResponse/ResponseCode` el **tipo de nota** del
    /// catálogo 09 (el motivo), y en `BillingReference/.../DocumentTypeCode` el tipo
    /// del documento modificado, del catálogo 01. OpenUBL xbuilder 5.1.1 pone
    /// `comprobanteAfectadoTipo` en **los dos**: su plantilla `creditNote.xml` nunca
    /// renderiza `tipoNota`, aunque `TipoNotaCreditoRule` lo normalice.
    ///
    /// Es el mismo patrón que el centavo de E22: la librería rellena un campo sola y
    /// el XML **igual valida**, porque `01` y `03` son motivos legales del catálogo 09.
    /// Una nota sobre factura saldría siempre como `01` (anulación de la operación) y
    /// una sobre boleta como `03` (corrección de la descripción). Una devolución de dos
    /// planchas informada a SUNAT como la anulación de la factura entera.
    ///
    /// Comprobado renderizando: con `tipoNota("07")` el XML sale con
    /// `<cbc:ResponseCode>01</cbc:ResponseCode>`. Por eso se corrige después de
    /// renderizar, y si la plantilla cambia de forma el método **revienta** en vez de
    /// dejar pasar un motivo equivocado.
    static String corregirMotivoDelCatalogo09(String xml, String motivo) {
        var patron = java.util.regex.Pattern.compile(
                "(<cac:DiscrepancyResponse>.*?<cbc:ResponseCode>)([^<]*)(</cbc:ResponseCode>)",
                java.util.regex.Pattern.DOTALL);
        var encontrado = patron.matcher(xml);
        if (!encontrado.find())
            throw new IllegalStateException("La nota de crédito no trae DiscrepancyResponse/ResponseCode: "
                    + "OpenUBL cambió la plantilla y el motivo del catálogo 09 no se puede corregir");
        String corregido = encontrado.replaceFirst("$1" + java.util.regex.Matcher.quoteReplacement(motivo) + "$3");
        var verificacion = patron.matcher(corregido);
        if (!verificacion.find() || !motivo.equals(verificacion.group(2)))
            throw new IllegalStateException("No se pudo fijar el motivo " + motivo + " en el XML de la nota");
        return corregido;
    }

    public byte[] notaCredito(NotaCredito entrada) {
        CreditNote input = CreditNote.builder()
                .serie(entrada.serie()).numero(entrada.correlativo()).fechaEmision(entrada.fecha())
                .moneda("PEN")
                .tipoNota(entrada.motivoCodigo())
                .comprobanteAfectadoSerieNumero(entrada.serieNumeroModificado())
                .comprobanteAfectadoTipo(entrada.tipoSunatModificado())
                .sustentoDescripcion(entrada.motivoDescripcion())
                .proveedor(Proveedor.builder().ruc(entrada.rucEmisor()).razonSocial(entrada.razonSocialEmisor()).build())
                .cliente(cliente(entrada.tipoDocumentoCliente(), entrada.numeroDocumentoCliente(), entrada.nombreCliente()))
                .tasaIgv(new BigDecimal("0.18"))
                // Mismos importes ya redondeados por línea que la factura (ver E22): la
                // plantilla de la nota incluye el mismo `document-line.xml`, así que sin
                // `iscBaseImponible` reaparece el centavo.
                .detalles(entrada.items().stream().map(i -> DocumentoVentaDetalle.builder()
                        .descripcion(i.descripcion()).unidadMedida(codigoUnidad(i.unidadSunat())).cantidad(i.cantidad())
                        .precio(i.valorUnitario()).precioConImpuestos(false).tasaIgv(new BigDecimal("0.18"))
                        .igv(i.igv()).igvBaseImponible(i.valorVenta()).igvTipo("10")
                        .iscBaseImponible(i.valorVenta()).isc(BigDecimal.ZERO)
                        .totalImpuestos(i.igv()).build()).toList())
                .build();
        enricher.enrich(input);
        BigDecimal op = entrada.items().stream().map(Item::valorVenta).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal igv = entrada.items().stream().map(Item::igv).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal total = entrada.items().stream().map(Item::importe).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (op.add(igv).compareTo(total) != 0)
            throw new IllegalArgumentException("Los totales XML no cuadran con los importes de la nota de crédito");
        String xml = TemplateProducer.getInstance().getCreditNote().data(input).render();
        if (!xml.contains(entrada.serie() + "-" + entrada.correlativo()))
            throw new IllegalStateException("OpenUBL generó una nota de crédito incompleta");
        xml = corregirMotivoDelCatalogo09(xml, entrada.motivoCodigo());
        validarTotalesXml(xml, op, igv, total, "CreditNoteLine");
        return bytesUtf8(xml);
    }

    /// `venta_item.unidad_sunat` guarda el valor del contrato; el XML necesita
    /// el código del catálogo 03 de SUNAT. Antes se pasaba tal cual, así que
    /// una factura real salía con unitCode="METRO", que no existe en el
    /// catálogo. No apareció antes porque la boleta de E11a viajó por resumen
    /// diario, que no lleva la unidad de cada ítem.
    static String codigoUnidad(String unidadDelContrato) {
        if (unidadDelContrato == null) return "NIU";
        return switch (unidadDelContrato) {
            case "UNIDAD" -> "NIU";
            case "METRO" -> "MTR";
            case "SERVICIO" -> "ZZ";
            default -> throw new IllegalArgumentException(
                    "Unidad fuera del catálogo 03 de SUNAT: " + unidadDelContrato);
        };
    }

    private void validarTotalesXml(String xml, BigDecimal op, BigDecimal igv, BigDecimal total) {
        validarTotalesXml(xml, op, igv, total, "InvoiceLine");
    }

    private void validarTotalesXml(String xml, BigDecimal op, BigDecimal igv, BigDecimal total, String elementoLinea) {
        try {
            var factory=javax.xml.parsers.DocumentBuilderFactory.newInstance(); factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
            var document=factory.newDocumentBuilder().parse(new java.io.ByteArrayInputStream(bytesUtf8(xml)));
            BigDecimal base=new BigDecimal(document.getElementsByTagNameNS("*","TaxableAmount").item(0).getTextContent());
            BigDecimal impuesto=new BigDecimal(document.getElementsByTagNameNS("*","TaxAmount").item(0).getTextContent());
            BigDecimal pagable=new BigDecimal(document.getElementsByTagNameNS("*","PayableAmount").item(0).getTextContent());
            if(base.compareTo(op)!=0 || impuesto.compareTo(igv)!=0 || pagable.compareTo(total)!=0)
                throw new IllegalArgumentException("Los totales XML generados no coinciden con los importes fiscales (base="+base+", igv="+impuesto+", total="+pagable+")");
            // Y las líneas tienen que sumar exactamente lo declarado en el encabezado.
            BigDecimal sumaLineas=BigDecimal.ZERO;
            var lineas=document.getElementsByTagNameNS("*",elementoLinea);
            if(lineas.getLength()==0) throw new IllegalStateException("El XML no tiene ninguna "+elementoLinea);
            for(int n=0;n<lineas.getLength();n++)
                for(var hijo=lineas.item(n).getFirstChild();hijo!=null;hijo=hijo.getNextSibling())
                    if("LineExtensionAmount".equals(hijo.getLocalName())) sumaLineas=sumaLineas.add(new BigDecimal(hijo.getTextContent().trim()));
            if(sumaLineas.compareTo(op)!=0)
                throw new IllegalArgumentException("Las líneas del XML no suman el valor de venta declarado (líneas="+sumaLineas+", declarado="+op+")");
        } catch (IllegalArgumentException e) { throw e; }
        catch (Exception e) { throw new IllegalStateException("No se pudieron validar los totales del XML generado",e); }
    }

    public byte[] resumen(ResumenDiario entrada) {
        if (entrada.boletas().size() > 500) throw new IllegalArgumentException("Cada resumen diario admite como máximo 500 comprobantes");
        SummaryDocuments input = SummaryDocuments.builder().numero(entrada.correlativo())
                .fechaEmisionComprobantes(entrada.fecha())
                .proveedor(Proveedor.builder().ruc(entrada.rucEmisor()).razonSocial(entrada.razonSocialEmisor()).build())
                .comprobantes(entrada.boletas().stream().filter(b -> entrada.fecha().equals(b.fechaEmision())).map(b -> SummaryDocumentsItem.builder().tipoOperacion("1")
                        .comprobante(Comprobante.builder().tipoComprobante(Catalog1_Invoice.BOLETA.getCode())
                                .serieNumero(b.serie()+"-"+b.correlativo()).moneda("PEN")
                                .cliente(cliente(b.tipoDocumentoCliente(), b.numeroDocumentoCliente(), b.nombreCliente()))
                                .valorVenta(ComprobanteValorVenta.builder().importeTotal(b.total()).gravado(b.valorVenta()).build())
                                .impuestos(ComprobanteImpuestos.builder().igv(b.igv()).build()).build()).build()).toList())
                .build();
        enricher.enrich(input);
        String xml = TemplateProducer.getInstance().getSummaryDocuments().data(input).render();
        String igvScheme = "<cac:TaxScheme>\n                        <cbc:ID>1000</cbc:ID>";
        if (xml.contains(igvScheme)) {
            xml = xml.replace(igvScheme, "<cbc:Percent>18.00</cbc:Percent>\n                    " + igvScheme);
        } else if (!entrada.boletas().isEmpty()) {
            throw new IllegalStateException("El resumen diario no contiene el TaxScheme de IGV esperado");
        }
        return bytesUtf8(xml);
    }

    /** Divide el día en bloques SUNAT de hasta 500 y asigna un correlativo consecutivo a cada uno. */
    public List<ResumenGenerado> resumenes(ResumenDiario entrada) {
        List<Boleta> delDia = entrada.boletas().stream().filter(b -> entrada.fecha().equals(b.fechaEmision())).toList();
        List<ResumenGenerado> resultado = new ArrayList<>();
        for (int inicio = 0, bloque = 0; inicio < delDia.size(); inicio += 500, bloque++) {
            int fin = Math.min(inicio + 500, delDia.size());
            ResumenDiario parte = new ResumenDiario(entrada.rucEmisor(), entrada.razonSocialEmisor(), entrada.fecha(),
                    entrada.correlativo() + bloque, delDia.subList(inicio, fin));
            resultado.add(new ResumenGenerado(parte.correlativo(), resumen(parte), parte.boletas().stream().map(Boleta::correlativo).toList()));
        }
        return List.copyOf(resultado);
    }

    public byte[] comunicacionBaja(Baja entrada) {
        VoidedDocuments input = VoidedDocuments.builder().numero(entrada.correlativo())
                .fechaEmision(entrada.fechaEnvio()).fechaEmisionComprobantes(entrada.fechaComprobante())
                .moneda("PEN").proveedor(Proveedor.builder().ruc(entrada.rucEmisor()).razonSocial(entrada.razonSocialEmisor()).build())
                .comprobantes(entrada.comprobantes().stream().map(c -> VoidedDocumentsItem.builder()
                        .serie(c.serie()).numero(c.correlativo()).tipoComprobante(c.tipo().equals("FACTURA")
                                ? Catalog1.FACTURA.getCode() : Catalog1.BOLETA.getCode())
                        .descripcionSustento(c.motivo()).build()).toList()).build();
        enricher.enrich(input);
        return bytesUtf8(TemplateProducer.getInstance().getVoidedDocument().data(input).render());
    }

    private byte[] bytesUtf8(String xml) {
        return xml.replace("encoding=\"ISO-8859-1\"", "encoding=\"UTF-8\"")
                .getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private Cliente cliente(String tipo, String numero, String nombre) {
        String catalogo = switch (tipo) { case "DNI" -> Catalog6.DNI.getCode(); case "RUC" -> Catalog6.RUC.getCode();
            case "CE" -> Catalog6.EXTRANJERIA.getCode(); default -> Catalog6.DOC_TRIB_NO_DOM_SIN_RUC.getCode(); };
        return Cliente.builder().tipoDocumentoIdentidad(catalogo).numeroDocumentoIdentidad(numero == null ? "-" : numero).nombre(nombre).build();
    }

    public record Item(String descripcion, String unidadSunat, BigDecimal cantidad, BigDecimal valorUnitario,
                       BigDecimal valorVenta, BigDecimal igv, BigDecimal importe) { }
    public record Factura(String rucEmisor, String razonSocialEmisor, String serie, int correlativo, LocalDate fecha,
                          String tipoDocumentoCliente, String numeroDocumentoCliente, String nombreCliente, List<Item> items) { }
    /// `tipoSunatModificado` es el catálogo 01 del documento que se corrige (`01` factura,
    /// `03` boleta); `motivoCodigo` es el catálogo 09. Son dos catálogos distintos y la
    /// plantilla de OpenUBL los confunde: ver `corregirMotivoDelCatalogo09`.
    public record NotaCredito(String rucEmisor, String razonSocialEmisor, String serie, int correlativo, LocalDate fecha,
                              String tipoDocumentoCliente, String numeroDocumentoCliente, String nombreCliente,
                              String serieNumeroModificado, String tipoSunatModificado,
                              String motivoCodigo, String motivoDescripcion, List<Item> items) { }
    public record Boleta(LocalDate fechaEmision, String serie, int correlativo, String tipoDocumentoCliente, String numeroDocumentoCliente,
                         String nombreCliente, BigDecimal valorVenta, BigDecimal igv, BigDecimal total) { }
    public record ResumenDiario(String rucEmisor, String razonSocialEmisor, LocalDate fecha, int correlativo, List<Boleta> boletas) { }
    public record ResumenGenerado(int correlativo, byte[] xmlFirmado, List<Integer> correlativosBoleta) { }
    public record ComprobanteBaja(String tipo, String serie, int correlativo, String motivo) { }
    public record Baja(String rucEmisor, String razonSocialEmisor, LocalDate fechaEnvio, LocalDate fechaComprobante,
                       int correlativo, List<ComprobanteBaja> comprobantes) { }
}
