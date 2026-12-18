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

    // Entrambi gli endpoint usano gli stessi messaggi pubblici. I dettagli tecnici
    // dell’eccezione restano nei log perché possono includere dati della richiesta.
    @ExceptionHandler(ResourceAccessException.class)
    ProblemDetail unreachable(ResourceAccessException ex) {
        // L'eccezione come ultimo argomento fa stampare anche lo stack trace,
        // utile per capire dove la chiamata al servizio esterno si è interrotta.
        String detail = "Servizio esterno irraggiungibile";
        log.error("{}: {}", detail, ex.getMessage(), ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, detail);
    }

    @ExceptionHandler(RestClientException.class)
    ProblemDetail invalidResponse(RestClientException ex) {
        String detail = "Risposta del servizio esterno non valida";
        log.error("{}: {}", detail, ex.getMessage(), ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, detail);
    }
}
