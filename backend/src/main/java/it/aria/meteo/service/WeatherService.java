package it.aria.meteo.service;

import it.aria.meteo.dto.City;
import it.aria.meteo.dto.Forecast;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

@Service
@RequiredArgsConstructor
public class WeatherService {

    // Open-Meteo richiede un solo parametro per gruppo, con i campi separati da virgole.
    private static final String CURRENT_FIELDS = String.join(
        ",",
        "temperature_2m",
        "relative_humidity_2m",
        "apparent_temperature",
        "is_day",
        "weather_code",
        "wind_speed_10m",
        "surface_pressure"
    );

    private static final String HOURLY_FIELDS = String.join(
        ",",
        "temperature_2m",
        "weather_code",
        "is_day",
        "precipitation_probability"
    );

    private static final String DAILY_FIELDS = String.join(
        ",",
        "weather_code",
        "temperature_2m_max",
        "temperature_2m_min",
        "sunrise",
        "sunset",
        "precipitation_probability_max",
        "uv_index_max"
    );

    private final RestClient weatherClient;

    private record SearchResult(List<City> results) {}

    public List<City> search(String name) {
        var response = weatherClient
            .get()
            .uri(
                "https://geocoding-api.open-meteo.com/v1/search?name={name}&language=it&count=6",
                name.strip()
            )
            .retrieve()
            .body(SearchResult.class);

        // Il provider omette results quando non trova località.
        return response == null || response.results() == null ? List.of() : response.results();
    }

    public Forecast forecast(double latitude, double longitude) {
        // Con timezone=auto le date sono locali alla città, anche per chi consulta dall'estero.
        var uri = UriComponentsBuilder.fromUriString("https://api.open-meteo.com/v1/forecast")
            .queryParam("latitude", latitude)
            .queryParam("longitude", longitude)
            .queryParam("current", CURRENT_FIELDS)
            .queryParam("hourly", HOURLY_FIELDS)
            .queryParam("daily", DAILY_FIELDS)
            .queryParam("timezone", "auto")
            .build()
            .toUri();

        var response = weatherClient.get().uri(uri).retrieve().body(Forecast.class);

        if (response == null) {
            throw new RestClientException("Previsioni mancanti");
        }

        return response;
    }
}
