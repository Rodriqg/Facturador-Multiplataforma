package pe.vidrieria.facturador.consulta;

public interface ConsultaDocumentoPort {
    Object consultar(String tipo, String numero);
}
