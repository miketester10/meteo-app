package it.aria.meteo.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

@RestControllerAdvice
public class ProviderErrors {

    @ExceptionHandler(ResourceAccessException.class)
    ProblemDetail unreachable() {
        return ProblemDetail.forStatusAndDetail(
            HttpStatus.SERVICE_UNAVAILABLE,
            "Open-Meteo irraggiungibile"
        );
    }

    @ExceptionHandler(RestClientException.class)
    ProblemDetail invalidResponse() {
        return ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_GATEWAY,
            "Risposta di Open-Meteo non valida"
        );
    }
}
