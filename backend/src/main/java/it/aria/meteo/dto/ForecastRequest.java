package it.aria.meteo.dto;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import it.aria.meteo.exception.InvalidCoordinateException;
import jakarta.validation.constraints.NotBlank;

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

    public double latitudeValue() {
        return parse(latitude, "latitude", -90, 90,
            "La latitudine minima è -90", "La latitudine massima è 90");
    }

    public double longitudeValue() {
        return parse(longitude, "longitude", -180, 180,
            "La longitudine minima è -180", "La longitudine massima è 180");
    }

    private double parse(
        String value, String field, double min, double max, String minMessage, String maxMessage
    ) {
        String clean = value.strip();
        // Gli spazi interni e NaN non sono coordinate: un solo messaggio chiaro.
        if (clean.contains(" ") || clean.equalsIgnoreCase("NaN")) {
            throw new InvalidCoordinateException(field, "Inserisci una coordinata numerica valida");
        }
        double number;
        try {
            number = Double.parseDouble(clean);
        } catch (NumberFormatException ex) {
            throw new InvalidCoordinateException(field, "Inserisci una coordinata numerica valida");
        }
        if (!Double.isFinite(number)) {
            throw new InvalidCoordinateException(field, "Inserisci una coordinata numerica valida");
        }
        if (number < min) {
            throw new InvalidCoordinateException(field, minMessage);
        }
        if (number > max) {
            throw new InvalidCoordinateException(field, maxMessage);
        }
        return number;
    }
}
