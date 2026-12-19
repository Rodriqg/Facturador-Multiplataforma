package pe.vidrieria.facturador.comun;

/// Catálogo N.º 1 del Anexo N.º 8 de SUNAT: el código del tipo de comprobante, y la
/// denominación con la que ese tipo va impreso.
///
/// Vive acá, y no en `emision` ni en `venta`, porque lo necesitan los dos y **el mismo tipo
/// tiene que dar el mismo código en los dos lados**. Estuvo duplicado entre
/// `EmisionFacturasWorker` y `VentaPdfService`, y si esas dos copias se hubieran
/// desincronizado el resultado era un comprobante cuyo XML se llama `...-07-...` y cuyo QR
/// dice `03`: SUNAT lo acepta y el documento queda mal tipificado para siempre.
///
/// Las dos notas de crédito comparten el `07`: el catálogo distingue por tipo de documento,
/// no por lo que la nota modifica.
public final class Catalogo01 {
    private Catalogo01() { }

    /// El código que va en el nombre del archivo XML y en el campo 2 del QR.
    public static String codigo(String tipoDelContrato) {
        return switch (tipoDelContrato == null ? "" : tipoDelContrato) {
            case "FACTURA" -> "01";
            case "BOLETA" -> "03";
            case "NOTA_CREDITO_BOLETA", "NOTA_CREDITO_FACTURA" -> "07";
            default -> throw new IllegalArgumentException("Tipo sin código del catálogo 01: " + tipoDelContrato);
        };
    }

    /// La denominación impresa. El Anexo N.º 3 la exige **antes de la numeración**, y para el
    /// documento que una nota modifica manda "sustituirse el código de tipo de documento por
    /// la denominación de éste": o sea "FACTURA ELECTRÓNICA", nunca el `01`.
    public static String denominacion(String tipoDelContrato) {
        return switch (tipoDelContrato == null ? "" : tipoDelContrato) {
            case "FACTURA" -> "FACTURA ELECTRÓNICA";
            case "BOLETA" -> "BOLETA DE VENTA ELECTRÓNICA";
            case "NOTA_CREDITO_BOLETA", "NOTA_CREDITO_FACTURA" -> "NOTA DE CRÉDITO ELECTRÓNICA";
            default -> throw new IllegalArgumentException("Tipo sin denominación impresa: " + tipoDelContrato);
        };
    }
}
