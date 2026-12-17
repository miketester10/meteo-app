package it.aria.meteo.dto;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// Double distingue una coordinata assente dal valore valido zero.
@Schema(
    description = "Parametri della query GET /api/forecast",
    requiredProperties = { "latitude", "longitude" }
)
public record ForecastRequest(
    @Parameter(
        description = "Latitudine in gradi, da -90 a 90 inclusi.",
        example = "41.89193",
        required = true
    )
    @NotNull(message = "La latitudine è obbligatoria")
    @Min(value = -90, message = "La latitudine minima è -90")
    @Max(value = 90, message = "La latitudine massima è 90")
    Double latitude,
    @Parameter(
        description = "Longitudine in gradi, da -180 a 180 inclusi.",
        example = "12.51133",
        required = true
    )
    @NotNull(message = "La longitudine è obbligatoria")
    @Min(value = -180, message = "La longitudine minima è -180")
    @Max(value = 180, message = "La longitudine massima è 180")
    Double longitude
) {}
