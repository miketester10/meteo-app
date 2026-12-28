package it.aria.meteo.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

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

    // RestClientResponseException arriva quando Open-Meteo risponde davvero con
    // uno status HTTP 4xx/5xx. È una sottoclasse di RestClientException: Spring
    // sceglie questo handler perché più specifico, non per l'ordine nel file.
    @ExceptionHandler(RestClientResponseException.class)
    ProblemDetail providerHttpError(RestClientResponseException ex) {
        int statusProvider = ex.getStatusCode().value();

        // 429: limite di richieste di Open-Meteo raggiunto. Propagarlo come 429
        // permette al client di distinguerlo dagli altri errori del provider.
        if (statusProvider == HttpStatus.TOO_MANY_REQUESTS.value()) {
            String detail = "Troppe richieste al servizio meteo, riprova più tardi";
            log.error("{}: {}", detail, ex.getMessage(), ex);
            return ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, detail);
        }

        // Gli altri status HTTP del provider restano un 502 per il client, così
        // il contratto non cambia; il log mostra lo status reale ricevuto.
        String detail = "Risposta del servizio esterno non valida";
        log.error("{} (status provider {}): {}", detail, statusProvider, ex.getMessage(), ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, detail);
    }

    // Restano qui solo le RestClientException lanciate da WeatherService per
    // risposte assenti o incomplete, che non sono errori HTTP del provider.
    @ExceptionHandler(RestClientException.class)
    ProblemDetail invalidResponse(RestClientException ex) {
        String detail = "Risposta del servizio esterno non valida";
        log.error("{}: {}", detail, ex.getMessage(), ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, detail);
    }
}
