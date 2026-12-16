package it.aria.meteo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

// Descrive in Swagger il JSON restituito da Spring Boot per gli errori di validazione.
public record BadRequestResponse(
    Instant timestamp,
    @Schema(example = "400") int status,
    @Schema(example = "Bad Request") String error,
    @Schema(description = "Percorso della richiesta senza query") String path
) {}
