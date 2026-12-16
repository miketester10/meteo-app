package it.aria.meteo.service;

import it.aria.meteo.dto.City;
import it.aria.meteo.dto.Forecast;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
@RequiredArgsConstructor
public class WeatherService {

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
        var response = weatherClient
            .get()
            .uri(
                "https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}" +
                    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day," +
                    "weather_code,wind_speed_10m,surface_pressure" +
                    "&hourly=temperature_2m,weather_code,is_day,precipitation_probability" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise," +
                    "sunset,precipitation_probability_max,uv_index_max" +
                    "&timezone=auto",
                latitude,
                longitude
            )
            .retrieve()
            .body(Forecast.class);

        if (response == null) {
            throw new RestClientException("Previsioni mancanti");
        }

        return response;
    }
}
