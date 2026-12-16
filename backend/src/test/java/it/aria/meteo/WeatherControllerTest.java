package it.aria.meteo;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import it.aria.meteo.controller.ProviderErrors;
import it.aria.meteo.controller.WeatherController;
import it.aria.meteo.dto.City;
import it.aria.meteo.service.WeatherService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

class WeatherControllerTest {

    // MockMvc passa per Spring MVC, mentre il mock evita richieste vere al provider.
    private final WeatherService service = mock(WeatherService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new WeatherController(service))
        .setControllerAdvice(new ProviderErrors())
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
    void reportsNetworkFailure() throws Exception {
        when(service.forecast(0, 0)).thenThrow(new ResourceAccessException("timeout"));
        mvc.perform(get("/api/forecast?latitude=0&longitude=0"))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void reportsInvalidProviderResponse() throws Exception {
        when(service.search("prova")).thenThrow(new RestClientException("errore provider"));
        mvc.perform(get("/api/cities?name=prova"))
            .andExpect(status().isBadGateway())
            .andExpect(jsonPath("$.status").value(502));
    }
}
