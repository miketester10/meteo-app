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
        description = "Latitudine in gradi, da -90 a 90 inclusi. Usa il punto decimale, senza spazi interni.",
        example = "41.89193",
        schema = @Schema(type = "string", pattern = ForecastRequest.DECIMAL),
        required = true
    )
    @NotBlank(message = "La latitudine è obbligatoria")
    String latitude,
    @Parameter(
        description = "Longitudine in gradi, da -180 a 180 inclusi. Usa il punto decimale, senza spazi interni.",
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

    // rejectValue registra una violazione senza interrompere il controllo dell’altra coordinata.
    public void validate(Errors errors) {
        check(errors, "latitude", latitude, 90, "La latitudine");
        check(errors, "longitude", longitude, 180, "La longitudine");
    }

    private static void check(Errors errors, String field, String value, int limit, String label) {
        if (value == null || value.isBlank()) {
            return; // Il messaggio per i campi obbligatori è già gestito da @NotBlank.
        }
        if (!value.matches(DECIMAL)) {
            errors.rejectValue(field, "typeMismatch", "Inserisci una coordinata numerica valida");
            return;
        }

        // Il confronto decimale evita di arrotondare a 90 un valore appena oltre il limite.
        var number = new BigDecimal(value);
        if (number.compareTo(BigDecimal.valueOf(-limit)) < 0) {
            errors.rejectValue(field, "Min", label + " minima è -" + limit);
        } else if (number.compareTo(BigDecimal.valueOf(limit)) > 0) {
            errors.rejectValue(field, "Max", label + " massima è " + limit);
        }
    }
}
