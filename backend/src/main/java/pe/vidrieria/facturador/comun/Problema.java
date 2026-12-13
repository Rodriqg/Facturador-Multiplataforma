package pe.vidrieria.facturador.comun;

import java.util.List;

public record Problema(String title, int status, String detail, String codigo,
                       List<ErrorCampo> errores) {
    public record ErrorCampo(String campo, String mensaje) { }
}
