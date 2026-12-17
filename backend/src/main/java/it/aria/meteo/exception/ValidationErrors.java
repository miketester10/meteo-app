package it.aria.meteo.exception;

import it.aria.meteo.controller.WeatherController;
import java.util.TreeMap;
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
        var errors = new TreeMap<String, String>();
        for (var error : ex.getBindingResult().getFieldErrors()) {
            // Gli errori di conversione possono contenere il valore inviato e dettagli Java.
            if (error.isBindingFailure()) {
                errors.put(error.getField(), "Inserisci una coordinata numerica valida");
            } else if ("NotBlank".equals(error.getCode())) {
                errors.put(error.getField(), error.getDefaultMessage());
            } else {
                errors.putIfAbsent(error.getField(), error.getDefaultMessage());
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
