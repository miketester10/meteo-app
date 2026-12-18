package it.aria.meteo.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.aria.meteo.dto.BadRequestResponse;
import it.aria.meteo.dto.City;
import it.aria.meteo.dto.CitySearchRequest;
import it.aria.meteo.dto.Forecast;
import it.aria.meteo.dto.ForecastRequest;
import it.aria.meteo.service.WeatherService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.Validator;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Meteo")
@ApiResponse(
    responseCode = "400",
    description = "Parametri non validi. errors contiene un array di messaggi per ciascun campo.",
    content = @Content(
        mediaType = "application/problem+json",
        schema = @Schema(implementation = BadRequestResponse.class)
    )
)
@ApiResponse(
    responseCode = "502",
    description = "Open-Meteo ha restituito un errore HTTP o una risposta non leggibile.",
    content = @Content(
        mediaType = "application/problem+json",
        schema = @Schema(implementation = ProblemDetail.class)
    )
)
@ApiResponse(
    responseCode = "503",
    description = "Open-Meteo irraggiungibile per un errore di rete o un timeout.",
    content = @Content(
        mediaType = "application/problem+json",
        schema = @Schema(implementation = ProblemDetail.class)
    )
)
public class WeatherController {

    private final WeatherService weatherService;

    // Aggiungiamo i controlli numerici a @Valid solo per le previsioni.
    @InitBinder("forecastRequest")
    void forecastBinder(WebDataBinder binder) {
        binder.addValidators(Validator.forType(ForecastRequest.class, ForecastRequest::validate));
    }

    @GetMapping("/cities")
    @Operation(
        summary = "Cerca città per nome",
        description = "I campi di CitySearchRequest sono parametri della query. I risultati sono in italiano, quando disponibile."
    )
    @ApiResponse(
        responseCode = "200",
        description = "Fino a sei località. Se non ci sono corrispondenze la lista è vuota.",
        content = @Content(
            mediaType = "application/json",
            array = @ArraySchema(schema = @Schema(implementation = City.class))
        )
    )
    public List<City> search(@Valid @ParameterObject @ModelAttribute CitySearchRequest request) {
        return weatherService.search(request.name());
    }

    @GetMapping("/forecast")
    @Operation(
        summary = "Ottieni le previsioni per coordinate",
        description = "Usa coordinate decimali senza esponenti. Un 400 riporta tutti i campi non validi. Data e ora seguono il fuso locale delle coordinate."
    )
    @ApiResponse(
        responseCode = "200",
        description = "Condizioni attuali e previsioni orarie e giornaliere per sette giorni.",
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = Forecast.class)
        )
    )
    public Forecast forecast(@Valid @ParameterObject @ModelAttribute ForecastRequest request) {
        return weatherService.forecast(
            Double.parseDouble(request.latitude()), Double.parseDouble(request.longitude())
        );
    }
}
