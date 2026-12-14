package pe.vidrieria.facturador.emision;

public class EmisionTimeoutException extends RuntimeException {
    public EmisionTimeoutException(String mensaje, Throwable causa) { super(mensaje, causa); }
}
