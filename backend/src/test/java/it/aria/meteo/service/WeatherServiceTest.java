package it.aria.meteo.service;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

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
            .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        service.forecast(-33.86, 151.21);

        server.verify();
    }
}
