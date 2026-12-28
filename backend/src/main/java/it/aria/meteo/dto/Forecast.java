package it.aria.meteo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

// Manteniamo i nomi di Open-Meteo per condividere lo stesso formato con il client React.
// Le annotazioni dichiarano il contratto del backend: una previsione è valida
// solo se tutte le sezioni e le serie essenziali sono presenti.
public record Forecast(
    @Valid @NotNull Current current,
    @Valid @NotNull Hourly hourly,
    @Valid @NotNull Daily daily
) {
    @Schema(description = "Condizioni attuali.")
    // I wrapper Double/Integer distinguono un campo assente (null) da uno
    // zero reale: con i primitivi Jackson trasformerebbe entrambi in 0.
    public record Current(
        @Schema(description = "Ora locale in formato ISO 8601") @NotBlank String time,
        @Schema(description = "Temperatura a 2 metri (°C)") @NotNull Double temperature_2m,
        @Schema(description = "Umidità relativa (%)") @NotNull Integer relative_humidity_2m,
        @Schema(description = "Temperatura percepita (°C)") @NotNull Double apparent_temperature,
        @Schema(description = "1 per il giorno, 0 per la notte") @NotNull Integer is_day,
        @Schema(description = "Codice meteo WMO") @NotNull Integer weather_code,
        @Schema(description = "Velocità del vento a 10 metri (km/h)") @NotNull Double wind_speed_10m,
        @Schema(description = "Pressione al suolo (hPa)") @NotNull Double surface_pressure
    ) {}

    @Schema(description = "Tutti gli elementi allo stesso indice si riferiscono alla stessa ora.")
    public record Hourly(
        @Schema(description = "Ora locale in formato ISO 8601")
        @NotEmpty List<@NotBlank String> time,
        @Schema(description = "Temperatura a 2 metri (°C)")
        @NotEmpty List<@NotNull Double> temperature_2m,
        @Schema(description = "Codice meteo WMO")
        @NotEmpty List<@NotNull Integer> weather_code,
        @Schema(description = "1 per il giorno, 0 per la notte")
        @NotEmpty List<@NotNull Integer> is_day,
        // La serie deve esistere, ma il singolo valore può essere null.
        @Schema(description = "Probabilità di precipitazioni (%)")
        @NotEmpty List<Integer> precipitation_probability
    ) {}

    @Schema(
        description = "Tutti gli elementi allo stesso indice si riferiscono allo stesso giorno."
    )
    public record Daily(
        @Schema(description = "Data locale in formato AAAA-MM-GG")
        @NotEmpty List<@NotBlank String> time,
        @Schema(description = "Codice meteo WMO")
        @NotEmpty List<@NotNull Integer> weather_code,
        @Schema(description = "Temperatura massima (°C)")
        @NotEmpty List<@NotNull Double> temperature_2m_max,
        @Schema(description = "Temperatura minima (°C)")
        @NotEmpty List<@NotNull Double> temperature_2m_min,
        // Alba, tramonto, probabilità e UV possono mancare per singoli
        // giorni: richiediamo le serie, non ogni singolo valore.
        @Schema(description = "Alba in ora locale")
        @NotEmpty List<String> sunrise,
        @Schema(description = "Tramonto in ora locale")
        @NotEmpty List<String> sunset,
        @Schema(description = "Probabilità massima di precipitazioni (%)")
        @NotEmpty List<Integer> precipitation_probability_max,
        @Schema(description = "Indice UV massimo")
        @NotEmpty List<Double> uv_index_max
    ) {}
}
