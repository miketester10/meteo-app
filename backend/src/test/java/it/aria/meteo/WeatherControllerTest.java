package it.aria.meteo;

import static org.assertj.core.api.Assertions.assertThat;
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
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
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
        var city = new City(1L, "Città di prova", null, "Italia", 45.0, 10.0);
        when(service.search("prova")).thenReturn(List.of(city));

        mvc.perform(get("/api/cities").param("name", "prova"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value(city.name()));
        verify(service).search("prova");
    }

    @Test
    void stripsCityNameBeforeValidationAndSearch() throws Exception {
        var city = new City(1L, "Roma", null, "Italia", 41.89, 12.49);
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
    void bothValidationHandlersReturnTheSameProblemFormat() throws Exception {
        // Copriamo sia la validazione Jakarta sia la conversione manuale delle coordinate.
        for (String url : List.of("/api/cities?name=x", "/api/forecast?latitude=abc&longitude=0")) {
            mvc.perform(get(url))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("Uno o più parametri non sono validi"))
                .andExpect(jsonPath("$.instance").value(url.substring(0, url.indexOf('?'))))
                .andExpect(jsonPath("$.errors").isMap())
                .andExpect(jsonPath("$.type").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.properties").doesNotHaveJsonPath());
        }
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
    void reportsLatitudeAndLongitudeErrorsTogether() throws Exception {
        // Entrambe sbagliate: il 400 deve contenerle tutte e due, non solo la prima.
        mvc.perform(get("/api/forecast?latitude=abc&longitude=xyz"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.latitude")
                .value(contains("Inserisci una coordinata numerica valida")))
            .andExpect(jsonPath("$.errors.longitude")
                .value(contains("Inserisci una coordinata numerica valida")));
        mvc.perform(get("/api/forecast?latitude=91&longitude=-200"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.latitude")
                .value(contains("La latitudine massima è 90")))
            .andExpect(jsonPath("$.errors.longitude")
                .value(contains("La longitudine minima è -180")));
        // Anche spazio interno e NaN insieme: parseDouble rifiuta il primo,
        // isFinite ferma il secondo, ed entrambi finiscono nella risposta.
        mvc.perform(get("/api/forecast").param("latitude", "1 2").param("longitude", "NaN"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.latitude")
                .value(contains("Inserisci una coordinata numerica valida")))
            .andExpect(jsonPath("$.errors.longitude")
                .value(contains("Inserisci una coordinata numerica valida")));
        verifyNoInteractions(service);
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
            .andExpect(jsonPath("$.detail").value("Servizio esterno irraggiungibile"))
            .andExpect(jsonPath("$.status").value(503))
            .andExpect(jsonPath("$.properties").doesNotHaveJsonPath());
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void logsMissingGeocodingResponse(CapturedOutput output) throws Exception {
        String reason = "Risposta da Geocoding mancante";
        when(service.search("prova")).thenThrow(new RestClientException(reason));

        mvc.perform(get("/api/cities?name=prova").accept("text/html"))
            .andExpect(status().isBadGateway())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.detail").value("Risposta del servizio esterno non valida"))
            .andExpect(jsonPath("$.status").value(502))
            .andExpect(jsonPath("$.properties").doesNotHaveJsonPath());

        // Il motivo preciso serve a chi consulta i log, mentre il client riceve un messaggio generico.
        assertThat(output.getAll()).contains(reason);
    }

    @Test
    void reportsGeocodingTimeout() throws Exception {
        when(service.search("prova")).thenThrow(new ResourceAccessException("timeout"));

        mvc.perform(get("/api/cities?name=prova"))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.detail").value("Servizio esterno irraggiungibile"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Risposta da Open-Meteo mancante", "Previsioni incomplete"})
    @ExtendWith(OutputCaptureExtension.class)
    void logsInvalidForecastResponse(String reason, CapturedOutput output) throws Exception {
        when(service.forecast(0, 0)).thenThrow(new RestClientException(reason));

        mvc.perform(get("/api/forecast?latitude=0&longitude=0"))
            .andExpect(status().isBadGateway())
            .andExpect(jsonPath("$.detail").value("Risposta del servizio esterno non valida"));

        assertThat(output.getAll()).contains(reason);
    }

    @Test
    void returnsTooManyRequestsWhenProviderReturns429() throws Exception {
        // Simuliamo che Open-Meteo abbia risposto con uno status HTTP 429.
        HttpClientErrorException errore429 = HttpClientErrorException.create(
            HttpStatus.TOO_MANY_REQUESTS, "Too Many Requests",
            null, new byte[0], StandardCharsets.UTF_8);
        when(service.search("Roma")).thenThrow(errore429);

        mvc.perform(get("/api/cities?name=Roma"))
            .andExpect(status().isTooManyRequests())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.status").value(429))
            .andExpect(jsonPath("$.detail").value(
                "Troppe richieste al servizio meteo, riprova più tardi"));
    }

    @Test
    void returnsBadGatewayWhenProviderReturnsOtherHttpError() throws Exception {
        // Un errore HTTP del provider diverso da 429 resta un 502 per il client.
        HttpServerErrorException errore500 = HttpServerErrorException.create(
            HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
            null, new byte[0], StandardCharsets.UTF_8);
        when(service.forecast(0, 0)).thenThrow(errore500);

        mvc.perform(get("/api/forecast?latitude=0&longitude=0"))
            .andExpect(status().isBadGateway())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.status").value(502))
            .andExpect(jsonPath("$.detail").value("Risposta del servizio esterno non valida"));
    }
}
