package it.aria.meteo.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

// Il costruttore privato impedisce di creare istanze di questa classe di sole costanti.
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class OpenMeteoFields {

    // Open-Meteo richiede un solo parametro per gruppo, con i campi separati da virgole.
    public static final String CURRENT = String.join(
        ",",
        "temperature_2m",
        "relative_humidity_2m",
        "apparent_temperature",
        "is_day",
        "weather_code",
        "wind_speed_10m",
        "surface_pressure"
    );

    public static final String HOURLY = String.join(
        ",",
        "temperature_2m",
        "weather_code",
        "is_day",
        "precipitation_probability"
    );

    public static final String DAILY = String.join(
        ",",
        "weather_code",
        "temperature_2m_max",
        "temperature_2m_min",
        "sunrise",
        "sunset",
        "precipitation_probability_max",
        "uv_index_max"
    );
}
