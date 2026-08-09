package com.vidrieria.sistemavidrieria.common.exception;

public class ClienteNoEncontradoException extends RuntimeException{
    public ClienteNoEncontradoException(String mensaje){
        super(mensaje);
    }
}
