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
    @NotNull
    @Min(-90)
    @Max(90)
    Double latitude,
    @Parameter(
        description = "Longitudine in gradi, da -180 a 180 inclusi.",
        example = "12.51133",
        required = true
    )
    @NotNull
    @Min(-180)
    @Max(180)
    Double longitude
) {}
