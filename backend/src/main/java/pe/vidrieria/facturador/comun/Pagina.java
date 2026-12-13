package pe.vidrieria.facturador.comun;

import java.util.List;
import org.springframework.data.domain.Page;

public record Pagina<T>(List<T> items, long total, int page, int size) {
    public static <T> Pagina<T> desde(Page<T> resultados) {
        return new Pagina<>(resultados.getContent(), resultados.getTotalElements(),
            resultados.getNumber(), resultados.getSize());
    }
}
