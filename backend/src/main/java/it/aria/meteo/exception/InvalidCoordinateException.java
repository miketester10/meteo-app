package it.aria.meteo.exception;

import lombok.Getter;

// Errore di dominio unchecked: ValidationErrors lo trasforma in un ProblemDetail 400.
@Getter
public class InvalidCoordinateException extends RuntimeException {

    private final String field;

    public InvalidCoordinateException(String field, String message) {
        super(message);
        this.field = field;
    }
}
