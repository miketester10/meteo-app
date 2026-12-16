package it.aria.meteo.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Località e coordinate geografiche in gradi.")
public record City(
    @Schema(description = "Identificativo GeoNames") long id,
    String name,
    @Schema(description = "Regione o prima suddivisione amministrativa, se disponibile")
    String admin1,
    @Schema(description = "Paese, se disponibile") String country,
    double latitude,
    double longitude
) {}
