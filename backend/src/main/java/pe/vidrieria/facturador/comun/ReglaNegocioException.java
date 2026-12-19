package pe.vidrieria.facturador.comun;

/// Una regla del dominio que el cuerpo del request no puede saber de antemano: el
/// documento no admite nota, el tope acumulado se pasa, la factura todavía no está
/// aceptada. El contrato (`openapi.yaml`) las declara **422**, no 400: los datos
/// están bien formados, lo que no se cumple es una regla del negocio.
///
/// Ojo: `FACTURA_REQUIERE_RUC` y las demás validaciones de E4 siguen devolviendo
/// **400** porque viajan como `IllegalArgumentException`, y la app de E9c ya
/// depende de ese código. No se unificó acá a propósito; cambiarlo rompe la app.
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) { super(mensaje); }
}
