package pe.vidrieria.facturador.emision;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GeneradorXmlSunatTest {
    private final GeneradorXmlSunat generador = new GeneradorXmlSunat();

    /// `venta_item.unidad_sunat` guarda el valor del contrato (UNIDAD, METRO,
    /// SERVICIO), y `EmisionFacturasWorker` lo pasa tal cual. El XML, en cambio,
    /// necesita el código del catálogo 03. Las pruebas de acá le entregaban
    /// "NIU" a mano, así que nunca ejercitaron la traducción: una factura real
    /// salía con unitCode="METRO", que no existe en el catálogo.
    @Test void laUnidadDelContratoSeTraduceAlCatalogo03() throws Exception {
        assertEquals("NIU", unitCodeDe("UNIDAD"));
        assertEquals("MTR", unitCodeDe("METRO"));
        assertEquals("ZZ", unitCodeDe("SERVICIO"));
    }

    private String unitCodeDe(String unidadDelContrato) throws Exception {
        var doc = generador.factura(new GeneradorXmlSunat.Factura("20123456789", "Vidriería Demo", "F001", 42,
                LocalDate.of(2026, 12, 12), "RUC", "20111111111", "Cliente Demo", List.of(
                new GeneradorXmlSunat.Item("Vidrio cortado", unidadDelContrato, new BigDecimal("1"),
                        new BigDecimal("93.220000"), new BigDecimal("93.22"), new BigDecimal("16.78"),
                        new BigDecimal("110.00")))));
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance(); f.setNamespaceAware(true);
        Document xml = f.newDocumentBuilder().parse(new ByteArrayInputStream(doc));
        return xml.getElementsByTagNameNS("*", "InvoicedQuantity").item(0).getAttributes().item(0).getNodeValue();
    }

    @Test void facturaXmlMantieneCodigoNumeroUnidadYTotales() throws Exception {
        var doc = generador.factura(new GeneradorXmlSunat.Factura("20123456789", "Vidriería Demo", "F001", 42,
                LocalDate.of(2026, 12, 12), "RUC", "20111111111", "Cliente Demo", List.of(
                new GeneradorXmlSunat.Item("Vidrio cortado", "UNIDAD", new BigDecimal("1"), new BigDecimal("93.220000"),
                        new BigDecimal("93.22"), new BigDecimal("16.78"), new BigDecimal("110.00")),
                new GeneradorXmlSunat.Item("Accesorio", "UNIDAD", new BigDecimal("1"), new BigDecimal("11.016667"),
                        new BigDecimal("11.02"), new BigDecimal("1.98"), new BigDecimal("13.00")))));
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance(); f.setNamespaceAware(true);
        Document xml = f.newDocumentBuilder().parse(new ByteArrayInputStream(doc));
        assertEquals("01", xml.getElementsByTagNameNS("*", "InvoiceTypeCode").item(0).getTextContent());
        assertTrue(xml.getElementsByTagNameNS("*", "ID").item(0).getTextContent().contains("F001-42"));
        assertEquals("NIU", xml.getElementsByTagNameNS("*", "InvoicedQuantity").item(0).getAttributes().item(0).getNodeValue());
        assertTrue(xml.getDocumentElement().getTextContent().contains("123.00"));
    }

    /// La factura del centavo (F001-6 en el beta), con los importes tal como están guardados.
    /// El backend redondea cada línea y suma: 12.71 + 322.03 = 334.74. OpenUBL, si se le deja,
    /// suma `cantidad × valor unitario` en precisión completa (12.7118… + 322.0338… = 334.7457…)
    /// y redondea al final: 334.75. Decisión de Rodrigo (docs/estado.md): manda el total del
    /// backend, porque el XML tiene que coincidir con el comprobante que el cliente ya tiene.
    @Test void elXmlLlevaLosImportesYaRedondeadosPorLineaYLasLineasSumanElTotal() throws Exception {
        var doc = generador.factura(new GeneradorXmlSunat.Factura("20123456789", "Vidriería Demo", "F001", 6,
                LocalDate.of(2026, 12, 18), "RUC", "20111111111", "Cliente Demo", List.of(
                new GeneradorXmlSunat.Item("Vidrio incoloro de 6mm", "UNIDAD", new BigDecimal("5.0000"),
                        new BigDecimal("2.5423728814"), new BigDecimal("12.71"), new BigDecimal("2.29"), new BigDecimal("15.00")),
                new GeneradorXmlSunat.Item("Vidrio incoloro de 3mm", "UNIDAD", new BigDecimal("10.0000"),
                        new BigDecimal("32.2033898305"), new BigDecimal("322.03"), new BigDecimal("57.97"), new BigDecimal("380.00")))));
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance(); f.setNamespaceAware(true);
        Document xml = f.newDocumentBuilder().parse(new ByteArrayInputStream(doc));
        var xp = javax.xml.xpath.XPathFactory.newInstance().newXPath();
        java.util.function.Function<String, BigDecimal> uno = ruta -> {
            try { return new BigDecimal(xp.evaluate(ruta, xml).trim()); }
            catch (Exception e) { throw new AssertionError("no se pudo leer " + ruta, e); }
        };
        java.util.function.Function<String, List<BigDecimal>> varios = ruta -> {
            try {
                var nodos = (org.w3c.dom.NodeList) xp.evaluate(ruta, xml, javax.xml.xpath.XPathConstants.NODESET);
                var lista = new java.util.ArrayList<BigDecimal>();
                for (int i = 0; i < nodos.getLength(); i++) lista.add(new BigDecimal(nodos.item(i).getTextContent().trim()));
                return lista;
            } catch (Exception e) { throw new AssertionError("no se pudo leer " + ruta, e); }
        };
        String raiz = "/*[local-name()='Invoice']";
        String linea = raiz + "/*[local-name()='InvoiceLine']";
        String totalesPago = raiz + "/*[local-name()='LegalMonetaryTotal']";
        String impuestos = raiz + "/*[local-name()='TaxTotal']";

        // Cada línea lleva exactamente lo que el backend guardó, no cantidad × precio.
        assertEquals(List.of(new BigDecimal("12.71"), new BigDecimal("322.03")),
                varios.apply(linea + "/*[local-name()='LineExtensionAmount']"));
        assertEquals(List.of(new BigDecimal("12.71"), new BigDecimal("322.03")),
                varios.apply(linea + "/*[local-name()='TaxTotal']/*[local-name()='TaxSubtotal']/*[local-name()='TaxableAmount']"));
        assertEquals(List.of(new BigDecimal("2.29"), new BigDecimal("57.97")),
                varios.apply(linea + "/*[local-name()='TaxTotal']/*[local-name()='TaxAmount']"));

        // El encabezado es la suma de las líneas, y es lo que dice el comprobante impreso.
        assertEquals(new BigDecimal("334.74"), uno.apply(totalesPago + "/*[local-name()='LineExtensionAmount']"));
        assertEquals(new BigDecimal("334.74"), uno.apply(impuestos + "/*[local-name()='TaxSubtotal']/*[local-name()='TaxableAmount']"));
        assertEquals(new BigDecimal("60.26"), uno.apply(impuestos + "/*[local-name()='TaxAmount']"));
        assertEquals(new BigDecimal("60.26"), uno.apply(impuestos + "/*[local-name()='TaxSubtotal']/*[local-name()='TaxAmount']"));
        assertEquals(new BigDecimal("395.00"), uno.apply(totalesPago + "/*[local-name()='TaxInclusiveAmount']"));
        assertEquals(new BigDecimal("395.00"), uno.apply(totalesPago + "/*[local-name()='PayableAmount']"));

        BigDecimal sumaLineas = varios.apply(linea + "/*[local-name()='LineExtensionAmount']").stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal sumaIgvLineas = varios.apply(linea + "/*[local-name()='TaxTotal']/*[local-name()='TaxAmount']").stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, sumaLineas.compareTo(uno.apply(totalesPago + "/*[local-name()='LineExtensionAmount']")),
                "las líneas tienen que sumar exactamente el valor de venta declarado");
        assertEquals(0, sumaIgvLineas.compareTo(uno.apply(impuestos + "/*[local-name()='TaxAmount']")),
                "el IGV de las líneas tiene que sumar exactamente el IGV declarado");
    }

    @Test void resumenContieneSoloBoletasProporcionadasYEstado() throws Exception {
        var boletas = List.of(boleta(1, LocalDate.of(2026,12,12)), boleta(2, LocalDate.of(2026,12,12)),
                boleta(3, LocalDate.of(2026,12,12)), boleta(4, LocalDate.of(2026,12,11)));
        byte[] doc = generador.resumen(new GeneradorXmlSunat.ResumenDiario("20123456789", "Vidriería Demo",
                LocalDate.of(2026, 12, 12), 1, boletas));
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance(); f.setNamespaceAware(true);
        Document xml = f.newDocumentBuilder().parse(new ByteArrayInputStream(doc));
        assertEquals(3, xml.getElementsByTagNameNS("*", "SummaryDocumentsLine").getLength());
        assertTrue(xml.getDocumentElement().getTextContent().contains("B001-1"));
        assertTrue(xml.getDocumentElement().getTextContent().contains("B001-3"));
        assertFalse(xml.getDocumentElement().getTextContent().contains("B001-4"));
        assertEquals(3, xml.getElementsByTagNameNS("*", "ConditionCode").getLength());
        assertEquals(3, xml.getElementsByTagNameNS("*", "Percent").getLength());
        for (int i=0; i<xml.getElementsByTagNameNS("*", "Percent").getLength(); i++)
            assertEquals("18.00", xml.getElementsByTagNameNS("*", "Percent").item(i).getTextContent());
    }

    @Test void totalesInconsistentesSeRechazanAlConstruirXmlFactura() {
        var factura = new GeneradorXmlSunat.Factura("20123456789", "Vidriería Demo", "F001", 9,
                LocalDate.of(2026, 12, 12), "RUC", "20111111111", "Cliente Demo", List.of(
                new GeneradorXmlSunat.Item("Vidrio", "UNIDAD", BigDecimal.ONE, new BigDecimal("10"),
                        new BigDecimal("10.00"), new BigDecimal("1.80"), new BigDecimal("12.00"))));
        assertThrows(IllegalArgumentException.class, () -> generador.factura(factura));
    }

    @Test void bajaXmlIncluyeComprobanteYMotivo() throws Exception {
        byte[] doc = generador.comunicacionBaja(new GeneradorXmlSunat.Baja("20123456789", "Vidriería Demo",
                LocalDate.of(2026, 12, 13), LocalDate.of(2026, 12, 12), 1,
                List.of(new GeneradorXmlSunat.ComprobanteBaja("FACTURA", "F001", 42, "Error de emisión"))));
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance(); f.setNamespaceAware(true);
        Document xml = f.newDocumentBuilder().parse(new ByteArrayInputStream(doc));
        assertEquals(1, xml.getElementsByTagNameNS("*", "VoidedDocumentsLine").getLength());
        assertTrue(xml.getDocumentElement().getTextContent().contains("F001"));
        assertTrue(xml.getDocumentElement().getTextContent().contains("42"));
        assertTrue(xml.getDocumentElement().getTextContent().contains("Error de emisión"));
    }

    @Test void resumenesDivideBoletasEnBloquesDe500ConCorrelativoDiferente() throws Exception {
        var fecha = LocalDate.of(2026, 12, 12);
        var boletas = java.util.stream.IntStream.rangeClosed(1, 501).mapToObj(n -> boleta(n, fecha)).toList();
        var bloques = generador.resumenes(new GeneradorXmlSunat.ResumenDiario("20123456789", "Vidriería Demo", fecha, 8, boletas));
        assertEquals(2, bloques.size());
        assertEquals(8, bloques.get(0).correlativo());
        assertEquals(9, bloques.get(1).correlativo());
        assertEquals(500, bloques.get(0).correlativosBoleta().size());
        assertEquals(1, bloques.get(1).correlativosBoleta().size());
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance(); f.setNamespaceAware(true);
        assertEquals(500, f.newDocumentBuilder().parse(new ByteArrayInputStream(bloques.get(0).xmlFirmado()))
                .getElementsByTagNameNS("*", "SummaryDocumentsLine").getLength());
    }

    @Test void xmlSeFirmaConCertificadoAutofirmadoGeneradoEnFixture() throws Exception {
        var p12 = java.nio.file.Files.createTempFile("e6-fixture-", ".p12");
        try {
            java.nio.file.Files.deleteIfExists(p12);
            String keytool=java.nio.file.Path.of(System.getProperty("java.home"),"bin","keytool").toString();
            var proceso=new ProcessBuilder(keytool,"-genkeypair","-alias","fixture","-keyalg","RSA","-keysize","2048",
                    "-validity","2","-storetype","PKCS12","-keystore",p12.toString(),"-storepass","fixture-pass",
                    "-keypass","fixture-pass","-dname","CN=E6 Fixture","-noprompt").redirectErrorStream(true).start();
            assertEquals(0,proceso.waitFor(),new String(proceso.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
            var firma=new FirmadorXmlSunat(p12.toString(),"fixture-pass");
            byte[] xml=generador.factura(new GeneradorXmlSunat.Factura("20123456789","Vidriería Demo","F001",1,
                    LocalDate.of(2026,12,12),"RUC","20111111111","Cliente Demo",List.of(new GeneradorXmlSunat.Item(
                    "Vidrio","UNIDAD",BigDecimal.ONE,new BigDecimal("8.4745762712"),new BigDecimal("8.47"),new BigDecimal("1.53"),new BigDecimal("10.00")))));
            byte[] firmado=firma.firmar(xml);
            DocumentBuilderFactory factory=DocumentBuilderFactory.newInstance(); factory.setNamespaceAware(true);
            Document parsed=factory.newDocumentBuilder().parse(new ByteArrayInputStream(firmado));
            assertEquals(1,parsed.getElementsByTagNameNS("http://www.w3.org/2000/09/xmldsig#","Signature").getLength());
        } finally { java.nio.file.Files.deleteIfExists(p12); }
    }

    private GeneradorXmlSunat.Boleta boleta(int n, LocalDate date) {
        return new GeneradorXmlSunat.Boleta(date, "B001", n, "DNI", "12345678", "Comprador",
                new BigDecimal("10.00"), new BigDecimal("1.80"), new BigDecimal("11.80"));
    }
}
