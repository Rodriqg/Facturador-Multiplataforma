package pe.vidrieria.facturador.comun;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public final class Paginacion {
    private Paginacion() { }

    public static Pageable validar(int pagina, int tamano) {
        if (pagina < 0 || tamano < 1 || tamano > 200) {
            throw new IllegalArgumentException("Paginación fuera de rango");
        }
        return PageRequest.of(pagina, tamano);
    }
}
