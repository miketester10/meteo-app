package it.aria.meteo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;

// Descrive in Swagger il JSON restituito da Spring Boot per gli errori di validazione.
public record BadRequestResponse(
    @Schema(example = "about:blank") String type,
    @Schema(example = "400") int status,
    @Schema(example = "Bad Request") String title,
    String detail,
    @Schema(description = "Percorso della richiesta senza query") String instance,
    @Schema(description = "Tutti i messaggi per parametro, sempre in un array anche per un solo errore.")
    Map<String, List<String>> errors
) {}
