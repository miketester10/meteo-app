package it.aria.meteo.dto;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import it.aria.meteo.exception.InvalidCoordinateException;
import jakarta.validation.constraints.NotBlank;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Ricevo le coordinate come testo: convertendole io rifiuto anche "1 2" e "NaN",
// che Spring altrimenti trasformerebbe in 12.0 o in due errori contraddittori.
@Schema(
    description = "Parametri della query GET /api/forecast",
    requiredProperties = { "latitude", "longitude" }
)
public record ForecastRequest(
    @Parameter(
        description = "Latitudine in gradi, da -90 a 90 inclusi.",
        example = "41.89193",
        required = true
    )
    @NotBlank(message = "La latitudine è obbligatoria")
    String latitude,
    @Parameter(
        description = "Longitudine in gradi, da -180 a 180 inclusi.",
        example = "12.51133",
        required = true
    )
    @NotBlank(message = "La longitudine è obbligatoria")
    String longitude
) {

    // Le due coordinate già convertite e validate, pronte per il service.
    public record Coordinates(double latitude, double longitude) {
    }

    public Coordinates coordinates() {
        // Controllo entrambi i campi prima di lanciare: così il client riceve
        // in un solo 400 tutti gli errori, non solo il primo che incontro.
        Map<String, List<String>> errors = new LinkedHashMap<>();
        Double latitudeNumber = parseOrCollect(latitude, "latitude", -90, 90,
            "La latitudine minima è -90", "La latitudine massima è 90", errors);
        Double longitudeNumber = parseOrCollect(longitude, "longitude", -180, 180,
            "La longitudine minima è -180", "La longitudine massima è 180", errors);
        if (!errors.isEmpty()) {
            throw new InvalidCoordinateException(errors);
        }
        return new Coordinates(latitudeNumber, longitudeNumber);
    }

    private Double parseOrCollect(
        String value, String field, double min, double max,
        String minMessage, String maxMessage, Map<String, List<String>> errors
    ) {
        try {
            return parse(value, min, max, minMessage, maxMessage);
        } catch (IllegalArgumentException ex) {
            // Non rilancio subito: segno l'errore di questo campo e lascio
            // controllare anche l'altro, poi coordinates() li manda insieme.
            errors.put(field, List.of(ex.getMessage()));
            return null;
        }
    }

    private double parse(
        String value, double min, double max, String minMessage, String maxMessage
    ) {
        double number;
        try {
            // parseDouble rifiuta già da solo spazi interni come "1 2" e testi
            // non numerici: non serve un controllo manuale sullo spazio.
            number = Double.parseDouble(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Inserisci una coordinata numerica valida");
        }
        // parseDouble invece accetta "NaN" e "Infinity" senza lanciare:
        // isFinite li ferma qui, perché i confronti di range con NaN sono
        // sempre falsi e lo lascerebbero passare come coordinata valida.
        if (!Double.isFinite(number)) {
            throw new IllegalArgumentException("Inserisci una coordinata numerica valida");
        }
        if (number < min) {
            throw new IllegalArgumentException(minMessage);
        }
        if (number > max) {
            throw new IllegalArgumentException(maxMessage);
        }
        return number;
    }
}
