package com.tickethub.exception;

/** 409: la petición es válida pero el folio no está en un estado que la permita (o alguien lo cambió antes). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
