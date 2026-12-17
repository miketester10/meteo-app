package it.aria.meteo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;

// Descrive in Swagger il JSON restituito da Spring Boot per gli errori di validazione.
public record BadRequestResponse(
    @Schema(example = "about:blank") String type,
    @Schema(example = "400") int status,
    @Schema(example = "Bad Request") String title,
    String detail,
    @Schema(description = "Percorso della richiesta senza query") String instance,
    @Schema(description = "Messaggio per ogni parametro non valido") Map<String, String> errors
) {}
