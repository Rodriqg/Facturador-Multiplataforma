package pe.vidrieria.facturador.comun;

import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ErroresApi {
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Problema> invalido(IllegalArgumentException excepcion) {
        return respuesta(HttpStatus.BAD_REQUEST, "Datos inválidos", excepcion.getMessage(),
            "DATOS_INVALIDOS", List.of());
    }

    @ExceptionHandler(NoSuchElementException.class)
    ResponseEntity<Problema> noEncontrado(NoSuchElementException excepcion) {
        return respuesta(HttpStatus.NOT_FOUND, "No encontrado", excepcion.getMessage(),
            "NO_ENCONTRADO", List.of());
    }

    @ExceptionHandler(ReglaNegocioException.class)
    ResponseEntity<Problema> reglaNegocio(ReglaNegocioException excepcion) {
        return respuesta(HttpStatus.UNPROCESSABLE_ENTITY, "Regla de negocio", excepcion.getMessage(),
            "REGLA_NEGOCIO", List.of());
    }

    @ExceptionHandler(ConflictoException.class)
    ResponseEntity<Problema> conflicto(ConflictoException excepcion) {
        return respuesta(HttpStatus.CONFLICT, "Conflicto", excepcion.getMessage(),
            "CONFLICTO", List.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Problema> integridad(DataIntegrityViolationException excepcion) {
        return respuesta(HttpStatus.CONFLICT, "Conflicto", "El dato ya está registrado",
            "CONFLICTO", List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Problema> validacion(MethodArgumentNotValidException excepcion) {
        List<Problema.ErrorCampo> errores = excepcion.getBindingResult().getFieldErrors().stream()
            .map(error -> new Problema.ErrorCampo(error.getField(), error.getDefaultMessage()))
            .toList();
        return respuesta(HttpStatus.BAD_REQUEST, "Datos inválidos", "Revise los campos indicados",
            "DATOS_INVALIDOS", errores);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Problema> cuerpoInvalido(HttpMessageNotReadableException excepcion) {
        return respuesta(HttpStatus.BAD_REQUEST, "Datos inválidos", "El cuerpo JSON no cumple el formato esperado",
            "DATOS_INVALIDOS", List.of());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Problema> estadoHttp(ResponseStatusException excepcion) {
        HttpStatus estado = HttpStatus.valueOf(excepcion.getStatusCode().value());
        return respuesta(estado, estado.getReasonPhrase(), excepcion.getReason(),
            estado == HttpStatus.SERVICE_UNAVAILABLE ? "SERVICIO_NO_DISPONIBLE" : "ERROR_HTTP",
            List.of());
    }

    private ResponseEntity<Problema> respuesta(HttpStatus estado, String titulo, String detalle,
                                                String codigo, List<Problema.ErrorCampo> errores) {
        Problema problema = new Problema(titulo, estado.value(), detalle, codigo, errores);
        return ResponseEntity.status(estado)
            .contentType(MediaType.valueOf("application/problem+json"))
            .body(problema);
    }
}
