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
                        name)
                .retrieve()
                .body(SearchResult.class);

        // Body assente: il provider è guasto, non è "nessuna città trovata".
        if (response == null) {
            throw new RestClientException("Risposta ricerca città mancante");
        }

        // Il provider omette results quando non trova località.
        return response.results() == null ? List.of() : response.results();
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

        // Se manca una sezione obbligatoria la risposta è incompleta: meglio
        // un 502 qui che un 200 con null che rompe il frontend.
        if (response == null
                || response.current() == null
                || response.hourly() == null
                || response.daily() == null
                || response.current().time() == null
                || response.current().time().isBlank()
                || !validHourly(response.hourly())
                || !validDaily(response.daily())) {
            throw new RestClientException("Previsioni incomplete");
        }

        return response;
    }

    private boolean validHourly(Forecast.Hourly hourly) {
        return aligned(hourly.time(), hourly.temperature_2m(), hourly.weather_code(),
                hourly.is_day(), hourly.precipitation_probability())
                && complete(hourly.temperature_2m(), hourly.weather_code(), hourly.is_day());
    }

    private boolean validDaily(Forecast.Daily daily) {
        return aligned(daily.time(), daily.weather_code(), daily.temperature_2m_min(),
                daily.temperature_2m_max(), daily.sunrise(), daily.sunset(),
                daily.precipitation_probability_max(), daily.uv_index_max())
                && complete(daily.weather_code(), daily.temperature_2m_min(), daily.temperature_2m_max());
    }

    // Il frontend usa lo stesso indice per la data e per tutte le misure associate.
    private boolean aligned(List<String> times, List<?>... series) {
        if (times == null || times.isEmpty() || times.stream().anyMatch(t -> t == null || t.isBlank())) {
            return false;
        }
        for (var values : series) {
            if (values == null || values.size() != times.size()) {
                return false;
            }
        }
        return true;
    }

    // Alba, tramonto, probabilità di precipitazioni e UV ammettono singoli valori null.
    private boolean complete(List<?>... required) {
        for (var values : required) {
            if (values.stream().anyMatch(java.util.Objects::isNull)) {
                return false;
            }
        }
        return true;
    }
}
