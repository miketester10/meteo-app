package it.aria.meteo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

// Lo stesso tipo descrive in Swagger e restituisce al client gli errori di validazione.
@Getter
public final class ValidationProblemDetail extends ProblemDetail {

    @Schema(
        description = "Tutti i messaggi per parametro, sempre in un array anche per un solo errore.",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private final Map<String, List<String>> errors;

    public ValidationProblemDetail(Map<String, List<String>> errors) {
        super(HttpStatus.BAD_REQUEST.value());
        setDetail("Uno o più parametri non sono validi");
        this.errors = errors;
    }

    // Override solo per la documentazione Swagger/OpenAPI.
    // Nel JSON reale gli errori stanno al primo livello, in "errors",
    // e non esiste nessun campo "properties". Swagger però, vedendo
    // getProperties() ereditato da ProblemDetail, lo mostrerebbe nello
    // schema e farebbe credere al client di dover leggere
    // "properties.errors" invece di "errors".
    // Per questo lo nascondiamo con @Schema(hidden = true):
    // il comportamento a runtime non cambia, restituiamo super.
    @Override
    @Schema(hidden = true)
    public Map<String, Object> getProperties() {
        return super.getProperties();
    }
}
