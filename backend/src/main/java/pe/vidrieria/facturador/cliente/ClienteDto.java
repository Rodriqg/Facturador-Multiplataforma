package pe.vidrieria.facturador.cliente;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ClienteDto(
    UUID id,
    TipoDocumento tipoDocumento,
    String numeroDocumento,
    String nombre,
    String direccion,
    boolean frecuente,
    String telefono,
    String correo,
    boolean activo,
    OffsetDateTime creadoEn,
    OffsetDateTime actualizadoEn
) {
    public static ClienteDto desde(Cliente cliente) {
        return new ClienteDto(cliente.getId(), cliente.getTipoDocumento(),
            cliente.getNumeroDocumento(), cliente.getNombre(), cliente.getDireccion(),
            cliente.isFrecuente(), cliente.getTelefono(), cliente.getCorreo(),
            cliente.isActivo(), cliente.getCreadoEn(), cliente.getActualizadoEn());
    }
}
