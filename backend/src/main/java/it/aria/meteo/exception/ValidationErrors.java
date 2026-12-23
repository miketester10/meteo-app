package it.aria.meteo.exception;

import it.aria.meteo.controller.WeatherController;
import it.aria.meteo.dto.ValidationProblemDetail;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = WeatherController.class)
public class ValidationErrors {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ValidationProblemDetail invalidParameters(MethodArgumentNotValidException ex) {
        // LinkedHashMap mantiene l'ordine di inserimento dei campi: il JSON
        // di errore resta stabile tra richieste e ambienti diversi.
        Map<String, List<String>> errors = new LinkedHashMap<>();
        for (var error : ex.getBindingResult().getFieldErrors()) {
            // Gli errori di conversione possono contenere il valore inviato e dettagli Java.
            String message = error.isBindingFailure()
                ? "Inserisci una coordinata numerica valida"
                : error.getDefaultMessage();

            // Un nome vuoto viola sia NotBlank sia Size. Conserviamo tutti i messaggi del campo.
            errors.computeIfAbsent(error.getField(), field -> new ArrayList<>()).add(message);
        }

        return new ValidationProblemDetail(errors);
    }

    @ExceptionHandler(InvalidCoordinateException.class)
    public ValidationProblemDetail invalidCoordinate(InvalidCoordinateException ex) {
        // Stesso formato degli altri errori di validazione: errors con un array per campo.
        return new ValidationProblemDetail(ex.getErrors());
    }
}
