package it.aria.meteo.dto;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Parametri della query GET /api/cities", requiredProperties = { "name" })
public record CitySearchRequest(
    @Parameter(
        description = "Nome della località, da 2 a 80 caratteri, non solo spazi.",
        example = "Roma",
        required = true
    )
    @NotBlank(message = "Il nome della città è obbligatorio")
    @Size(min = 2, max = 80, message = "Il nome deve contenere da 2 a 80 caratteri")
    String name
) {
    // Normalizzo prima della validazione: "x " deve fallire @Size, " Roma " cerca Roma.
    public CitySearchRequest {
        if (name != null) {
            name = name.strip();
        }
    }
}
