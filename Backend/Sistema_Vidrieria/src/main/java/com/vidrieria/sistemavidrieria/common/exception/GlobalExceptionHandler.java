package com.vidrieria.sistemavidrieria.common.exception;

import com.vidrieria.sistemavidrieria.common.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ClienteNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> handleClienteNoEncontrado(ClienteNoEncontradoException ex){
        ErrorResponse error = new ErrorResponse("error", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(ComprobanteNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> handleComprobanteNoEncontrado(ComprobanteNoEncontradoException ex){
        ErrorResponse error = new ErrorResponse("error", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(CorreoDuplicadoException.class)
    public ResponseEntity<ErrorResponse> handleCorreoDuplicado(CorreoDuplicadoException ex){
        ErrorResponse error = new ErrorResponse("error", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(CuotaNoEncontradaException.class)
    public ResponseEntity<ErrorResponse> handleCuotaNoEncontrada(CuotaNoEncontradaException ex){
        ErrorResponse error = new ErrorResponse("error", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(DatosFaltantesException.class)
    public ResponseEntity<ErrorResponse> handleDatosFaltantes(DatosFaltantesException ex){
        ErrorResponse error = new ErrorResponse("error", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(NoOptionPermittedException.class)
    public ResponseEntity<ErrorResponse> handleNoOptionPermitted(NoOptionPermittedException ex){
        ErrorResponse error = new ErrorResponse("error", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(ProductoNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> handleProductoNoEncontrada(ProductoNoEncontradoException ex){
        ErrorResponse error = new ErrorResponse("error", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenerico(Exception ex){
        ErrorResponse error = new ErrorResponse("error", "Ocurrió un error inesperado");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

}
