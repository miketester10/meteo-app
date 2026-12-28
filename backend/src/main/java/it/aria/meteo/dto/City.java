package it.aria.meteo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

// Le annotazioni dichiarano il contratto del backend per ogni risultato
// Geocoding. I wrapper distinguono un campo assente da uno zero reale.
@Schema(description = "Località e coordinate geografiche in gradi.")
public record City(
    @Schema(description = "Identificativo GeoNames") @NotNull Long id,
    @NotBlank String name,
    @Schema(description = "Regione o prima suddivisione amministrativa, se disponibile")
    String admin1,
    @Schema(description = "Paese, se disponibile") String country,
    @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
    @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude
) {}
