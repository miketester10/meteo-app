package it.aria.meteo.config;

import it.aria.meteo.dto.ValidationProblemDetail;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.ProblemDetail;

@Configuration
public class OpenApiConfig {

    // Spring serializza le estensioni al primo livello del JSON. Swagger altrimenti
    // mostrerebbe anche un campo "properties" che il client non riceve.
    @Bean
    OpenApiCustomizer hideProblemDetailProperties() {
        return api -> {
            var schemas = api.getComponents().getSchemas();
            for (var model : List.of(ProblemDetail.class, ValidationProblemDetail.class)) {
                var schema = schemas.get(model.getSimpleName());
                if (schema != null && schema.getProperties() != null) {
                    schema.getProperties().remove("properties");
                }
            }
        };
    }
}
