package it.aria.meteo.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.aria.meteo.dto.City;
import it.aria.meteo.dto.CitySearchRequest;
import it.aria.meteo.dto.Forecast;
import it.aria.meteo.dto.ForecastRequest;
import it.aria.meteo.dto.ValidationProblemDetail;
import it.aria.meteo.service.WeatherService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Meteo")
public class WeatherController {

    private final WeatherService weatherService;

    @GetMapping("/cities")
    @Operation(
        summary = "Cerca città per nome",
        description = "CitySearchRequest rimuove gli spazi alle estremità prima di validare il nome. I risultati sono in italiano quando disponibili."
    )
    @ApiResponse(
        responseCode = "200",
        description = "Fino a sei località. Se non ci sono corrispondenze la lista è vuota.",
        content = @Content(
            mediaType = "application/json",
            array = @ArraySchema(schema = @Schema(implementation = City.class))
        )
    )
    @ApiResponse(
        responseCode = "400",
        description = "Parametri non validi. errors contiene una lista di messaggi per ogni campo segnalato.",
        content = @Content(
            mediaType = "application/problem+json",
            schema = @Schema(implementation = ValidationProblemDetail.class),
            examples = @ExampleObject(
                name = "Nome di un solo carattere",
                value = """
                        {
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Uno o più parametri non sono validi",
                          "instance": "/api/cities",
                          "errors": {
                            "name": ["Il nome deve contenere da 2 a 80 caratteri"]
                          }
                        }
                        """
            )
        )
    )
    @ApiResponse(
        responseCode = "429",
        description = "Limite di richieste del provider meteo raggiunto, riprovare più tardi.",
        content = @Content(
            mediaType = "application/problem+json",
            schema = @Schema(implementation = ProblemDetail.class),
            examples = @ExampleObject(
                name = "Troppe richieste al servizio meteo",
                value = """
                        {
                          "title": "Too Many Requests",
                          "status": 429,
                          "detail": "Troppe richieste al servizio meteo, riprova più tardi",
                          "instance": "/api/cities"
                        }
                        """
            )
        )
    )
    @ApiResponse(
        responseCode = "502",
        description = "Errore HTTP del provider diverso da 429 o risposta assente, illeggibile o con città incomplete. Se manca solo results, la ricerca restituisce 200 e una lista vuota.",
        content = @Content(
            mediaType = "application/problem+json",
            schema = @Schema(implementation = ProblemDetail.class),
            examples = @ExampleObject(
                name = "Risposta del servizio esterno non valida",
                value = """
                        {
                          "title": "Bad Gateway",
                          "status": 502,
                          "detail": "Risposta del servizio esterno non valida",
                          "instance": "/api/cities"
                        }
                        """
            )
        )
    )
    @ApiResponse(
        responseCode = "503",
        description = "Servizio esterno irraggiungibile per un errore di rete o un timeout.",
        content = @Content(
            mediaType = "application/problem+json",
            schema = @Schema(implementation = ProblemDetail.class),
            examples = @ExampleObject(
                name = "Timeout di connessione",
                value = """
                        {
                          "title": "Service Unavailable",
                          "status": 503,
                          "detail": "Servizio esterno irraggiungibile",
                          "instance": "/api/cities"
                        }
                        """
            )
        )
    )
    public List<City> search(@Valid @ParameterObject @ModelAttribute CitySearchRequest request) {
        return weatherService.search(request.name());
    }

    @GetMapping("/forecast")
    @Operation(
        summary = "Ottieni le previsioni per coordinate",
        description = """
            ForecastRequest riceve le coordinate come testo. Se entrambe sono presenti e non vuote,
            il controller verifica il formato numerico e gli intervalli. Gli orari sono locali.
            """
    )
    @ApiResponse(
        responseCode = "200",
        description = "Condizioni attuali e previsioni orarie e giornaliere per sette giorni.",
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = Forecast.class)
        )
    )
    @ApiResponse(
        responseCode = "400",
        description = "Parametri non validi. errors contiene una lista di messaggi per ogni campo segnalato.",
        content = @Content(
            mediaType = "application/problem+json",
            schema = @Schema(implementation = ValidationProblemDetail.class),
            examples = @ExampleObject(
                name = "Latitudine non numerica e longitudine sotto il minimo",
                value = """
                        {
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Uno o più parametri non sono validi",
                          "instance": "/api/forecast",
                          "errors": {
                            "latitude": ["Inserisci una coordinata numerica valida"],
                            "longitude": ["La longitudine minima è -180"]
                          }
                        }
                        """
            )
        )
    )
    @ApiResponse(
        responseCode = "429",
        description = "Limite di richieste del provider meteo raggiunto, riprovare più tardi.",
        content = @Content(
            mediaType = "application/problem+json",
            schema = @Schema(implementation = ProblemDetail.class),
            examples = @ExampleObject(
                name = "Troppe richieste al servizio meteo",
                value = """
                        {
                          "title": "Too Many Requests",
                          "status": 429,
                          "detail": "Troppe richieste al servizio meteo, riprova più tardi",
                          "instance": "/api/forecast"
                        }
                        """
            )
        )
    )
    @ApiResponse(
        responseCode = "502",
        description = "Errore HTTP del provider diverso da 429 o risposta assente, illeggibile o incompleta. Anche sezioni current, hourly o daily vuote o serie essenziali assenti producono 502.",
        content = @Content(
            mediaType = "application/problem+json",
            schema = @Schema(implementation = ProblemDetail.class),
            examples = @ExampleObject(
                name = "Risposta del servizio esterno non valida",
                value = """
                        {
                          "title": "Bad Gateway",
                          "status": 502,
                          "detail": "Risposta del servizio esterno non valida",
                          "instance": "/api/forecast"
                        }
                        """
            )
        )
    )
    @ApiResponse(
        responseCode = "503",
        description = "Servizio esterno irraggiungibile per un errore di rete o un timeout.",
        content = @Content(
            mediaType = "application/problem+json",
            schema = @Schema(implementation = ProblemDetail.class),
            examples = @ExampleObject(
                name = "Timeout di connessione",
                value = """
                        {
                          "title": "Service Unavailable",
                          "status": 503,
                          "detail": "Servizio esterno irraggiungibile",
                          "instance": "/api/forecast"
                        }
                        """
            )
        )
    )
    public Forecast forecast(@Valid @ParameterObject @ModelAttribute ForecastRequest request) {
        var coordinates = request.coordinates();
        return weatherService.forecast(coordinates.latitude(), coordinates.longitude());
    }
}
