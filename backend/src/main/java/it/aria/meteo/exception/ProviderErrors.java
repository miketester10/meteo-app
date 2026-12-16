package it.aria.meteo.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

// @Slf4j (Lombok) crea il logger "log": meglio di System.out.println perché
// ha livelli (error/warn/info), timestamp e può essere configurato/filtrato.
@Slf4j
@RestControllerAdvice
public class ProviderErrors {

    @ExceptionHandler(ResourceAccessException.class)
    ProblemDetail unreachable(ResourceAccessException ex) {
        // L'eccezione come ultimo argomento fa stampare anche lo stack trace,
        // utile per capire dove la chiamata a Open-Meteo si è interrotta.
        log.error("Open-Meteo irraggiungibile: {}", ex.getMessage(), ex);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Open-Meteo irraggiungibile");
    }

    @ExceptionHandler(RestClientException.class)
    ProblemDetail invalidResponse(RestClientException ex) {
        log.error("Risposta di Open-Meteo non valida: {}", ex.getMessage(), ex);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                "Risposta di Open-Meteo non valida");
    }
}
