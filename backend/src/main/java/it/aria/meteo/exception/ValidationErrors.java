package it.aria.meteo.exception;

import it.aria.meteo.controller.WeatherController;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = WeatherController.class)
public class ValidationErrors {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail invalidParameters(MethodArgumentNotValidException ex) {
        Map<String, List<String>> errors = new HashMap<>();
        for (var error : ex.getBindingResult().getFieldErrors()) {
            // Gli errori di conversione possono contenere il valore inviato e dettagli Java.
            String message = error.isBindingFailure()
                ? "Inserisci una coordinata numerica valida"
                : error.getDefaultMessage();

            // Un nome vuoto viola sia NotBlank sia Size. Conserviamo tutti i messaggi del campo.
            errors.computeIfAbsent(error.getField(), field -> new ArrayList<>()).add(message);
        }

        var problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST, "Uno o più parametri non sono validi"
        );
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(InvalidCoordinateException.class)
    public ProblemDetail invalidCoordinate(InvalidCoordinateException ex) {
        // Stesso formato degli altri errori di validazione: errors con un array per campo.
        var problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST, "Uno o più parametri non sono validi"
        );
        problem.setProperty("errors", Map.of(ex.getField(), List.of(ex.getMessage())));
        return problem;
    }
}
