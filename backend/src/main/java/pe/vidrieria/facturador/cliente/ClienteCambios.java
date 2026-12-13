package pe.vidrieria.facturador.cliente;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record ClienteCambios(
    @Size(max = 200) String nombre,
    @Size(max = 250) String direccion,
    @Size(max = 15) String telefono,
    @Email @Size(max = 100) String correo,
    Boolean frecuente,
    Boolean activo
) {
    public boolean vacio() {
        return nombre == null && direccion == null && telefono == null
            && correo == null && frecuente == null && activo == null;
    }
}
