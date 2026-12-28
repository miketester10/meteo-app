package it.aria.meteo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

// Manteniamo i nomi di Open-Meteo per condividere lo stesso formato con il client React.
public record Forecast(Current current, Hourly hourly, Daily daily) {
    @Schema(description = "Condizioni attuali.")
    // I wrapper Double/Integer distinguono un campo assente (null) da uno
    // zero reale: con i primitivi Jackson trasformerebbe entrambi in 0.
    public record Current(
        @Schema(description = "Ora locale in formato ISO 8601") String time,
        @Schema(description = "Temperatura a 2 metri (°C)") Double temperature_2m,
        @Schema(description = "Umidità relativa (%)") Integer relative_humidity_2m,
        @Schema(description = "Temperatura percepita (°C)") Double apparent_temperature,
        @Schema(description = "1 per il giorno, 0 per la notte") Integer is_day,
        @Schema(description = "Codice meteo WMO") Integer weather_code,
        @Schema(description = "Velocità del vento a 10 metri (km/h)") Double wind_speed_10m,
        @Schema(description = "Pressione al suolo (hPa)") Double surface_pressure
    ) {}

    @Schema(description = "Tutti gli elementi allo stesso indice si riferiscono alla stessa ora.")
    public record Hourly(
        @Schema(description = "Ora locale in formato ISO 8601") List<String> time,
        @Schema(description = "Temperatura a 2 metri (°C)") List<Double> temperature_2m,
        @Schema(description = "Codice meteo WMO") List<Integer> weather_code,
        @Schema(description = "1 per il giorno, 0 per la notte") List<Integer> is_day,
        @Schema(description = "Probabilità di precipitazioni (%)")
        List<Integer> precipitation_probability
    ) {}

    @Schema(
        description = "Tutti gli elementi allo stesso indice si riferiscono allo stesso giorno."
    )
    public record Daily(
        @Schema(description = "Data locale in formato AAAA-MM-GG") List<String> time,
        @Schema(description = "Codice meteo WMO") List<Integer> weather_code,
        @Schema(description = "Temperatura massima (°C)") List<Double> temperature_2m_max,
        @Schema(description = "Temperatura minima (°C)") List<Double> temperature_2m_min,
        @Schema(description = "Alba in ora locale") List<String> sunrise,
        @Schema(description = "Tramonto in ora locale") List<String> sunset,
        @Schema(description = "Probabilità massima di precipitazioni (%)")
        List<Integer> precipitation_probability_max,
        @Schema(description = "Indice UV massimo") List<Double> uv_index_max
    ) {}
}
