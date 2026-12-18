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

    // Spring serializza le estensioni al primo livello del JSON. Swagger altrimenti
    // mostrerebbe anche un campo "properties" che il client non riceve.
    @Override
    @Schema(hidden = true)
    public Map<String, Object> getProperties() {
        return super.getProperties();
    }
}
