package com.aluxe.common.exception;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, Object id) {
        super("%s con id %s no encontrado".formatted(resource, id));
    }
}
