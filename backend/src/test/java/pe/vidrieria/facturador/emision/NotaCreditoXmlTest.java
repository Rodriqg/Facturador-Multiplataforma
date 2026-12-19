package pe.vidrieria.facturador.emision;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/// XML de la nota de crédito. El caso que más importa es
/// `elMotivoDelCatalogo09LlegaAlXmlYNoElTipoDelDocumento`: ver el comentario de
/// `GeneradorXmlSunat.corregirMotivoDelCatalogo09`.
class NotaCreditoXmlTest {
    private final GeneradorXmlSunat generador = new GeneradorXmlSunat();

    /// OpenUBL 5.1.1 pone `comprobanteAfectadoTipo` (catálogo **01**) en el
    /// `ResponseCode`, donde SUNAT espera el motivo (catálogo **09**). Como `01` y `03`
    /// son motivos legales, el XML valida igual y la nota se informa con el motivo
    /// equivocado: una devolución por ítem viajaría como anulación de la operación.
    ///
    /// Si este test se cae, probablemente OpenUBL arregló su plantilla. Revisar
    /// `corregirMotivoDelCatalogo09` antes de tocar nada acá.
    @Test void elMotivoDelCatalogo09LlegaAlXmlYNoElTipoDelDocumento() throws Exception {
        for (String motivo : List.of("01", "02", "03", "06", "07", "09")) {
            var xml = parsear(generador.notaCredito(sobreFactura(motivo, dosPlanchasDe190())));
            assertEquals(motivo, texto(xml, "ResponseCode"),
                    "El ResponseCode tiene que ser el motivo del catálogo 09, no el tipo del documento");
            // Y el tipo del documento modificado sigue yendo donde corresponde.
            assertEquals("01", texto(xml, "DocumentTypeCode"));
            assertEquals("F001-6", texto(xml, "ReferenceID"));
        }
    }

    /// Romper el arreglo: si el XML llega sin el `DiscrepancyResponse` que la corrección
    /// necesita, el generador tiene que reventar y no dejar pasar un motivo equivocado.
    @Test void sinDiscrepancyResponseElGeneradorRevienta() {
        var sinBloque = "<CreditNote><cbc:ID>FN01-1</cbc:ID></CreditNote>";
        var falla = assertThrows(IllegalStateException.class,
                () -> GeneradorXmlSunat.corregirMotivoDelCatalogo09(sinBloque, "07"));
        assertTrue(falla.getMessage().contains("DiscrepancyResponse"), falla.getMessage());
    }

    @Test void laNotaSobreBoletaDeclaraElTipo03DelDocumentoModificado() throws Exception {
        var xml = parsear(generador.notaCredito(new GeneradorXmlSunat.NotaCredito("20123456789", "Vidriería Demo",
                "BN01", 1, LocalDate.of(2026, 12, 18), "DNI", "12345678", "Cliente Demo",
                "B001-5", "03", "06", "Devolución total", dosPlanchasDe190())));
        assertEquals("06", texto(xml, "ResponseCode"));
        assertEquals("03", texto(xml, "DocumentTypeCode"));
        assertEquals("B001-5", texto(xml, "ReferenceID"));
    }

    /// Los cinco casos de cálculo del contrato que llegan al XML. El tope y el encadenado
    /// son reglas del servidor, no del XML: van en `NotaCreditoReglasTest`.
    @Test void losImportesDelContratoLleganExactosAlXml() throws Exception {
        // Anulación total de la factura real del contrato: los diez ítems completos.
        assertImportes(generador.notaCredito(sobreFactura("01", List.of(
                        item("Vidrio 155", new BigDecimal("4"), new BigDecimal("131.355932"), new BigDecimal("525.42"), new BigDecimal("94.58"), new BigDecimal("620.00")),
                        item("Vidrio 190", new BigDecimal("6"), new BigDecimal("161.016949"), new BigDecimal("966.10"), new BigDecimal("173.90"), new BigDecimal("1140.00"))))),
                "1491.52", "268.48", "1760.00");
        // Devolución por ítem: 2 × 190.00
        assertImportes(generador.notaCredito(sobreFactura("07", dosPlanchasDe190())), "322.03", "57.97", "380.00");
        // Disminución en el valor: la REBAJA de 155 a 140 sobre 4 ítems, o sea 4 × 15.00
        assertImportes(generador.notaCredito(sobreFactura("09", List.of(
                        item("Rebaja", new BigDecimal("4"), new BigDecimal("12.711864"), new BigDecimal("50.85"), new BigDecimal("9.15"), new BigDecimal("60.00"))))),
                "50.85", "9.15", "60.00");
    }

    /// Regresión de E22 sobre la nota: la plantilla de la nota incluye el mismo
    /// `document-line.xml` que la factura, así que sin `iscBaseImponible` vuelve el
    /// centavo. Acá se comprueba sobre el caso exacto de E22 (12.71 + 322.03 = 334.74).
    @Test void lasLineasSumanElValorDeVentaSinElCentavoDeE22() throws Exception {
        var xml = parsear(generador.notaCredito(sobreFactura("07", List.of(
                item("Accesorio", new BigDecimal("5"), new BigDecimal("2.5423728814"), new BigDecimal("12.71"), new BigDecimal("2.29"), new BigDecimal("15.00")),
                item("Vidrio", new BigDecimal("10"), new BigDecimal("32.2033898305"), new BigDecimal("322.03"), new BigDecimal("57.97"), new BigDecimal("380.00"))))));
        assertEquals("334.74", texto(xml, "TaxableAmount"));
        var lineas = xml.getElementsByTagNameNS("*", "CreditNoteLine");
        assertEquals(2, lineas.getLength());
        var suma = BigDecimal.ZERO;
        for (int n = 0; n < lineas.getLength(); n++)
            for (var hijo = lineas.item(n).getFirstChild(); hijo != null; hijo = hijo.getNextSibling())
                if ("LineExtensionAmount".equals(hijo.getLocalName()))
                    suma = suma.add(new BigDecimal(hijo.getTextContent().trim()));
        assertEquals(0, new BigDecimal("334.74").compareTo(suma), "Las líneas sumaron " + suma);
    }

    @Test void unaNotaConImportesQueNoCuadranNoSeGenera() {
        var falla = assertThrows(IllegalArgumentException.class, () -> generador.notaCredito(sobreFactura("07", List.of(
                item("Descuadrado", new BigDecimal("1"), new BigDecimal("100.00"), new BigDecimal("100.00"),
                        new BigDecimal("18.00"), new BigDecimal("999.00"))))));
        assertTrue(falla.getMessage().contains("no cuadran"), falla.getMessage());
    }

    private void assertImportes(byte[] doc, String op, String igv, String total) throws Exception {
        var xml = parsear(doc);
        assertEquals(op, texto(xml, "TaxableAmount"));
        assertEquals(igv, texto(xml, "TaxAmount"));
        assertEquals(total, texto(xml, "PayableAmount"));
    }

    private static List<GeneradorXmlSunat.Item> dosPlanchasDe190() {
        return List.of(item("Vidrio templado", new BigDecimal("2"), new BigDecimal("161.016949"),
                new BigDecimal("322.03"), new BigDecimal("57.97"), new BigDecimal("380.00")));
    }

    private static GeneradorXmlSunat.Item item(String descripcion, BigDecimal cantidad, BigDecimal valorUnitario,
                                               BigDecimal valorVenta, BigDecimal igv, BigDecimal importe) {
        return new GeneradorXmlSunat.Item(descripcion, "UNIDAD", cantidad, valorUnitario, valorVenta, igv, importe);
    }

    private static GeneradorXmlSunat.NotaCredito sobreFactura(String motivo, List<GeneradorXmlSunat.Item> items) {
        return new GeneradorXmlSunat.NotaCredito("20123456789", "Vidriería Demo", "FN01", 1,
                LocalDate.of(2026, 12, 18), "RUC", "20557912879", "Cliente Demo",
                "F001-6", "01", motivo, "Motivo de prueba", items);
    }

    private static Document parsear(byte[] doc) throws Exception {
        var f = DocumentBuilderFactory.newInstance(); f.setNamespaceAware(true);
        return f.newDocumentBuilder().parse(new ByteArrayInputStream(doc));
    }

    private static String texto(Document xml, String etiqueta) {
        var nodos = xml.getElementsByTagNameNS("*", etiqueta);
        assertTrue(nodos.getLength() > 0, "El XML no trae ningún " + etiqueta);
        return nodos.item(0).getTextContent().trim();
    }
}
