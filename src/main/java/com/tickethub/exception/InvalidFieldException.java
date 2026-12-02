package com.tickethub.exception;

import lombok.Getter;

/** Un dato del body es inválido por una regla que solo se puede revisar contra la base (p. ej. categoría inactiva). */
@Getter
public class InvalidFieldException extends RuntimeException {

    private final String field;

    public InvalidFieldException(String field, String message) {
        super(message);
        this.field = field;
    }
}
