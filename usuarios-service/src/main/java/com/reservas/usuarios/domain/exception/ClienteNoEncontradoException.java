package com.reservas.usuarios.domain.exception;

public class ClienteNoEncontradoException extends RuntimeException {
    public ClienteNoEncontradoException(Long usuarioId) {
        super("No existe perfil de cliente para el usuario " + usuarioId);
    }
}
