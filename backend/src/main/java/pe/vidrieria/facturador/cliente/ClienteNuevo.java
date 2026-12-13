package pe.vidrieria.facturador.cliente;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record ClienteNuevo(
    @NotNull UUID id,
    @NotNull TipoDocumento tipoDocumento,
    @Size(max = 12) String numeroDocumento,
    @NotBlank @Size(max = 200) String nombre,
    @Size(max = 250) String direccion,
    Boolean frecuente,
    @Size(max = 15) String telefono,
    @Email @Size(max = 100) String correo
) { }
