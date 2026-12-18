package com.aluxe.common.exception;

/**
 * Credencial incorrecta en una operación de una sesión ya autenticada (p. ej. la contraseña
 * actual al cambiarla). Responde 403 y no 401, para que el cliente no lo confunda con una sesión
 * caducada y bloquee la bóveda.
 */
public class WrongCredentialsException extends RuntimeException {

    public WrongCredentialsException(String message) {
        super(message);
    }
}
