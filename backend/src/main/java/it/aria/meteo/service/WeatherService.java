package it.aria.meteo.service;

import it.aria.meteo.constants.OpenMeteoFields;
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

    private final RestClient weatherClient;

    private record SearchResult(List<City> results) {
    }

    public List<City> search(String name) {
        var response = weatherClient
                .get()
                .uri(
                        "https://geocoding-api.open-meteo.com/v1/search?name={name}&language=it&count=6",
                        name.strip())
                .retrieve()
                .body(SearchResult.class);

        // Il provider omette results quando non trova località.
        return response == null || response.results() == null ? List.of() : response.results();
    }

    public Forecast forecast(double latitude, double longitude) {
        // Con timezone=auto le date sono locali alla città, anche per chi consulta
        // dall'estero.
        var uri = UriComponentsBuilder.fromUriString("https://api.open-meteo.com/v1/forecast")
                .queryParam("latitude", latitude)
                .queryParam("longitude", longitude)
                .queryParam("current", OpenMeteoFields.CURRENT)
                .queryParam("hourly", OpenMeteoFields.HOURLY)
                .queryParam("daily", OpenMeteoFields.DAILY)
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
