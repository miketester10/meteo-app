package it.aria.meteo.dto;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import org.springframework.validation.Errors;

// Ricevo le coordinate come testo: convertendole io rifiuto anche "1 2" e "NaN",
// che Spring altrimenti trasformerebbe in 12.0 o in due errori contraddittori.
@Schema(
    description = "Parametri della query GET /api/forecast",
    requiredProperties = { "latitude", "longitude" }
)
public record ForecastRequest(
    @Parameter(
        description = "Latitudine in gradi, da -90 a 90 inclusi, con punto decimale.",
        example = "41.89193",
        schema = @Schema(type = "string", pattern = ForecastRequest.DECIMAL),
        required = true
    )
    @NotBlank(message = "La latitudine è obbligatoria")
    String latitude,
    @Parameter(
        description = "Longitudine in gradi, da -180 a 180 inclusi, con punto decimale.",
        example = "12.51133",
        schema = @Schema(type = "string", pattern = ForecastRequest.DECIMAL),
        required = true
    )
    @NotBlank(message = "La longitudine è obbligatoria")
    String longitude
) {

    public static final String DECIMAL = "^[+-]?(?:[0-9]+(?:[.][0-9]*)?|[.][0-9]+)$";

    public ForecastRequest {
        latitude = latitude == null ? null : latitude.strip();
        longitude = longitude == null ? null : longitude.strip();
    }

    // Gli spazi interni e NaN non sono coordinate. Registriamo un errore e proseguiamo con l'altro campo.
    public void validate(Errors errors) {
        check(latitude, "latitude", "La latitudine", 90, errors);
        check(longitude, "longitude", "La longitudine", 180, errors);
    }

    private static void check(String value, String field, String label, int limit, Errors errors) {
        if (value == null || value.isBlank()) return; // Già segnalato da @NotBlank.

        if (!value.matches(DECIMAL)) {
            errors.rejectValue(field, "typeMismatch", "Inserisci una coordinata numerica valida");
            return;
        }

        var number = new BigDecimal(value);
        if (number.compareTo(BigDecimal.valueOf(-limit)) < 0) {
            errors.rejectValue(field, "Min", label + " minima è -" + limit);
        } else if (number.compareTo(BigDecimal.valueOf(limit)) > 0) {
            errors.rejectValue(field, "Max", label + " massima è " + limit);
        }
    }
}
