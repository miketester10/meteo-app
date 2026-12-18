package it.aria.meteo;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import it.aria.meteo.controller.WeatherController;
import it.aria.meteo.dto.City;
import it.aria.meteo.exception.ProviderErrors;
import it.aria.meteo.exception.ValidationErrors;
import it.aria.meteo.service.WeatherService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

class WeatherControllerTest {

    // MockMvc passa per Spring MVC, mentre il mock evita richieste vere al provider.
    private final WeatherService service = mock(WeatherService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new WeatherController(service))
        .setControllerAdvice(new ProviderErrors(), new ValidationErrors())
        .build();

    @Test
    void returnsMatchingCities() throws Exception {
        var city = new City(1, "Città di prova", null, "Italia", 45, 10);
        when(service.search("prova")).thenReturn(List.of(city));

        mvc.perform(get("/api/cities").param("name", "prova"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value(city.name()));
        verify(service).search("prova");
    }

    @Test
    void stripsCityNameBeforeValidationAndSearch() throws Exception {
        var city = new City(1, "Roma", null, "Italia", 41.89, 12.49);
        when(service.search("Roma")).thenReturn(List.of(city));

        mvc.perform(get("/api/cities").param("name", " Roma "))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("Roma"));
        mvc.perform(get("/api/cities").param("name", "x "))
            .andExpect(status().isBadRequest());
        verify(service).search("Roma");
        verifyNoMoreInteractions(service);
    }

    @Test
    void rejectsInvalidInputBeforeCallingProvider() throws Exception {
        mvc.perform(get("/api/cities?name=x")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/forecast?latitude=91&longitude=0")).andExpect(
            status().isBadRequest()
        );
        mvc.perform(get("/api/forecast?latitude=0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/forecast?latitude=abc&longitude=0")).andExpect(
            status().isBadRequest()
        );
        mvc.perform(get("/api/cities")).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void explainsInvalidCoordinates() throws Exception {
        for (String url : List.of("/api/forecast", "/api/forecast?latitude=&longitude=")) {
            mvc.perform(get(url).accept("text/html"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.instance").value("/api/forecast"))
                .andExpect(jsonPath("$.errors.latitude").value(contains("La latitudine è obbligatoria")))
                .andExpect(jsonPath("$.errors.longitude").value(contains("La longitudine è obbligatoria")));
        }
        mvc.perform(get("/api/forecast?latitude=-10&longitude=-200").accept("application/json"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.latitude").doesNotExist())
            .andExpect(jsonPath("$.errors.longitude").value(contains("La longitudine minima è -180")));
        mvc.perform(get("/api/forecast?latitude=abc&longitude=0"))
            .andExpect(jsonPath("$.errors.latitude").value(contains("Inserisci una coordinata numerica valida")));
        verifyNoInteractions(service);
    }

    @Test
    void rejectsCoordinatesWithInnerSpacesAndNaN() throws Exception {
        // Spring convertirebbe "1 2" in 12.0: deve invece essere un 400 con un messaggio solo.
        mvc.perform(get("/api/forecast").param("latitude", "1 2").param("longitude", "0"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.latitude")
                .value(contains("Inserisci una coordinata numerica valida")));
        mvc.perform(get("/api/forecast?latitude=NaN&longitude=0"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.latitude")
                .value(contains("Inserisci una coordinata numerica valida")));
        mvc.perform(get("/api/forecast").param("latitude", "41.89").param("longitude", "4 1.89"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.longitude")
                .value(contains("Inserisci una coordinata numerica valida")));
        verifyNoInteractions(service);
    }

    @Test
    void reportsBothInvalidCoordinates() throws Exception {
        mvc.perform(get("/api/forecast?latitude=91&longitude=-181"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.latitude").value(contains("La latitudine massima è 90")))
            .andExpect(jsonPath("$.errors.longitude").value(contains("La longitudine minima è -180")));
        mvc.perform(get("/api/forecast?latitude=NaN&longitude="))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.latitude").value(contains("Inserisci una coordinata numerica valida")))
            .andExpect(jsonPath("$.errors.longitude").value(contains("La longitudine è obbligatoria")));
        mvc.perform(get("/api/forecast?latitude=&longitude=200"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.latitude").value(contains("La latitudine è obbligatoria")))
            .andExpect(jsonPath("$.errors.longitude").value(contains("La longitudine massima è 180")));
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "NaN", "Infinity", "1d", "0x1p2", "1e2", "1 2", "1,2"})
    void rejectsNonDecimalCoordinatesTogether(String value) throws Exception {
        mvc.perform(get("/api/forecast").param("latitude", value).param("longitude", value))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.latitude").value(contains("Inserisci una coordinata numerica valida")))
            .andExpect(jsonPath("$.errors.longitude").value(contains("Inserisci una coordinata numerica valida")));
        verifyNoInteractions(service);
    }

    @Test
    void acceptsBoundariesAndTrimsDecimalCoordinates() throws Exception {
        mvc.perform(get("/api/forecast?latitude=90&longitude=-180")).andExpect(status().isOk());
        mvc.perform(get("/api/forecast").param("latitude", " -90 ").param("longitude", "180"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/forecast?latitude=0&longitude=12.5")).andExpect(status().isOk());
        verify(service).forecast(90, -180);
        verify(service).forecast(-90, 180);
        verify(service).forecast(0, 12.5);
    }

    @Test
    void reportsAllCityNameViolationsWithoutAssumingTheirOrder() throws Exception {
        String required = "Il nome della città è obbligatorio";
        String length = "Il nome deve contenere da 2 a 80 caratteri";

        mvc.perform(get("/api/cities?name=").accept("text/html"))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.errors.name").value(containsInAnyOrder(required, length)));
        mvc.perform(get("/api/cities"))
            .andExpect(jsonPath("$.errors.name").value(contains(required)));
        mvc.perform(get("/api/cities?name=x"))
            .andExpect(jsonPath("$.errors.name").value(contains(length)));
        verifyNoInteractions(service);
    }

    @Test
    void reportsNetworkFailure() throws Exception {
        when(service.forecast(0, 0)).thenThrow(new ResourceAccessException("timeout"));
        mvc.perform(get("/api/forecast?latitude=0&longitude=0").accept("text/html"))
            .andExpect(status().isServiceUnavailable())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void reportsInvalidProviderResponse() throws Exception {
        when(service.search("prova")).thenThrow(new RestClientException("errore provider"));
        mvc.perform(get("/api/cities?name=prova").accept("text/html"))
            .andExpect(status().isBadGateway())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.status").value(502));
    }
}
