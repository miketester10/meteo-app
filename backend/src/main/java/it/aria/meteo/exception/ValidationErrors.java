package it.aria.meteo.exception;

import it.aria.meteo.controller.WeatherController;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = WeatherController.class)
public class ValidationErrors {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> invalidParameters(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        for (var error : ex.getBindingResult().getFieldErrors()) {
            // Gli errori di conversione possono contenere il valore inviato e dettagli Java.
            String message = error.isBindingFailure()
                ? "Inserisci una coordinata numerica valida"
                : error.getDefaultMessage();

            // Se il nome è vuoto, NotBlank ha la precedenza su Size.
            if ("NotBlank".equals(error.getCode())) {
                errors.put(error.getField(), message);
            } else {
                errors.putIfAbsent(error.getField(), message);
            }
        }

        var problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST, "Uno o più parametri non sono validi"
        );
        problem.setProperty("errors", errors);
        // Manteniamo il formato delle API anche quando il browser preferisce HTML.
        return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
    }
}
