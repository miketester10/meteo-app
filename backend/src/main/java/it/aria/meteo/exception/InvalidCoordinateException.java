package it.aria.meteo.exception;

import java.util.List;
import java.util.Map;
import lombok.Getter;

// Errore di dominio unchecked: ValidationErrors lo trasforma in un ProblemDetail 400.
// Raccoglie gli errori numerici dopo la verifica di presenza, così latitudine e longitudine
// possono essere segnalate insieme nella stessa risposta.
@Getter
public class InvalidCoordinateException extends RuntimeException {

    private final Map<String, List<String>> errors;

    public InvalidCoordinateException(Map<String, List<String>> errors) {
        super("Uno o più parametri non sono validi");
        this.errors = errors;
    }
}
