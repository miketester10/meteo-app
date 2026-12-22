package it.aria.meteo.service;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
            .andRespond(
                withSuccess(
                    // Jackson richiede i valori primitivi di Current anche nel JSON simulato.
                    """
                    {
                      "current": {
                        "time": "2026-01-01T12:00",
                        "temperature_2m": 22.5,
                        "relative_humidity_2m": 60,
                        "apparent_temperature": 23.0,
                        "is_day": 1,
                        "weather_code": 0,
                        "wind_speed_10m": 8.5,
                        "surface_pressure": 1013.0
                      },
                      "hourly": {},
                      "daily": {}
                    }
                    """,
                    MediaType.APPLICATION_JSON
                )
            );

        service.forecast(-33.86, 151.21);

        server.verify();
    }

    @Test
    void roundsCoordinatesBeforeCallingOpenMeteo() {
        // Coordinate precise in ingresso: a Open-Meteo devono arrivare solo
        // due decimali, così la posizione esatta non esce dal backend.
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var service = new WeatherService(builder.build());

        server
            .expect(requestTo(startsWith("https://api.open-meteo.com/v1/forecast?")))
            .andExpect(method(HttpMethod.GET))
            .andExpect(queryParam("latitude", "41.89"))
            .andExpect(queryParam("longitude", "12.51"))
            .andRespond(
                withSuccess(
                    // Come nel test sopra: Current ha campi primitivi, quindi il
                    // JSON simulato deve contenerli tutti, non basta {}.
                    """
                    {
                      "current": {
                        "time": "2026-01-01T12:00",
                        "temperature_2m": 12.5,
                        "relative_humidity_2m": 60,
                        "apparent_temperature": 11.0,
                        "is_day": 1,
                        "weather_code": 0,
                        "wind_speed_10m": 8.5,
                        "surface_pressure": 1013.0
                      },
                      "hourly": {},
                      "daily": {}
                    }
                    """,
                    MediaType.APPLICATION_JSON
                )
            );

        service.forecast(41.89193, 12.51133);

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

        var exception = assertThrows(
            RestClientException.class, () -> service.forecast(41.89, 12.49)
        );
        assertEquals("Previsioni incomplete", exception.getMessage());

        server.verify();
    }

    @Test
    void forecastWithMissingBodyThrows() {
        // Body completamente assente: guasto del provider, non previsioni incomplete.
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var service = new WeatherService(builder.build());

        server
            .expect(requestTo(startsWith("https://api.open-meteo.com/v1/forecast?")))
            .andRespond(withSuccess());

        var exception = assertThrows(
            RestClientException.class, () -> service.forecast(41.89, 12.49)
        );
        assertEquals("Risposta da Open-Meteo mancante", exception.getMessage());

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

        var exception = assertThrows(
            RestClientException.class, () -> service.search("Roma")
        );
        assertEquals("Risposta da Geocoding mancante", exception.getMessage());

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
