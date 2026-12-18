package it.aria.meteo.service;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class WeatherServiceTest {

    @Test
    void sendsForecastFieldsAndCoordinatesToOpenMeteo() {
        // Intercettiamo la richiesta HTTP per verificare l'URI senza dipendere dalla rete.
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var service = new WeatherService(builder.build());

        server
            .expect(requestTo(startsWith("https://api.open-meteo.com/v1/forecast?")))
            .andExpect(method(HttpMethod.GET))
            .andExpect(queryParam("latitude", "-33.86"))
            .andExpect(queryParam("longitude", "151.21"))
            .andExpect(
                queryParam(
                    "current",
                    "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m,surface_pressure"
                )
            )
            .andExpect(
                queryParam("hourly", "temperature_2m,weather_code,is_day,precipitation_probability")
            )
            .andExpect(
                queryParam(
                    "daily",
                    "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,precipitation_probability_max,uv_index_max"
                )
            )
            .andExpect(queryParam("timezone", "auto"))
            // Dati fittizi: Jackson richiede anche i campi numerici di current.
            .andRespond(withSuccess("""
                {
                  "current": {
                    "time":"2026-01-01T10:00", "temperature_2m":18, "relative_humidity_2m":60,
                    "apparent_temperature":17, "is_day":1, "weather_code":2,
                    "wind_speed_10m":9, "surface_pressure":1010
                  },
                  "hourly": {
                    "time":["2026-01-01T10:00"], "temperature_2m":[18], "weather_code":[2],
                    "is_day":[1], "precipitation_probability":[10]
                  },
                  "daily": {
                    "time":["2026-01-01"], "weather_code":[2], "temperature_2m_max":[21],
                    "temperature_2m_min":[11], "sunrise":["2026-01-01T06:00"],
                    "sunset":["2026-01-01T20:00"], "precipitation_probability_max":[10], "uv_index_max":[5]
                  }
                }
                """, MediaType.APPLICATION_JSON));

        service.forecast(-33.86, 151.21);

        server.verify();
    }

    @Test
    void forecastWithIncompleteProviderResponseThrows() {
        // Il provider risponde {}: mancano current, hourly e daily.
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var service = new WeatherService(builder.build());

        server
            .expect(requestTo(startsWith("https://api.open-meteo.com/v1/forecast?")))
            .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertThrows(RestClientException.class, () -> service.forecast(41.89, 12.49));

        server.verify();
    }

    @Test
    void searchWithMissingBodyThrows() {
        // Body completamente assente: guasto del provider, non lista vuota.
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var service = new WeatherService(builder.build());

        server
            .expect(requestTo(startsWith("https://geocoding-api.open-meteo.com/v1/search?")))
            .andRespond(withSuccess());

        assertThrows(RestClientException.class, () -> service.search("Roma"));

        server.verify();
    }

    @Test
    void searchWithoutResultsReturnsEmptyList() {
        // JSON valido senza results: nessuna città trovata, risposta legittima.
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var service = new WeatherService(builder.build());

        server
            .expect(requestTo(startsWith("https://geocoding-api.open-meteo.com/v1/search?")))
            .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertTrue(service.search("Xyzabc").isEmpty());

        server.verify();
    }
}
