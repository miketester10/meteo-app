package it.aria.meteo.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

@RestControllerAdvice
public class ProviderErrors {

    @ExceptionHandler(ResourceAccessException.class)
    ProblemDetail unreachable(ResourceAccessException ex) {
        System.out.println("[ERRORE]: " + ex.getMessage());
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Open-Meteo irraggiungibile");
    }

    @ExceptionHandler(RestClientException.class)
    ProblemDetail invalidResponse(RestClientException ex) {
        System.out.println("[ERRORE]: " + ex.getMessage());
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                "Risposta di Open-Meteo non valida");
    }
}
