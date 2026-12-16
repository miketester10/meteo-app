package it.aria.meteo.config;

import io.swagger.v3.core.converter.ModelConverters;
import it.aria.meteo.dto.CitySearchRequest;
import it.aria.meteo.dto.ForecastRequest;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    // @ParameterObject espande i record nella query. Li mostriamo anche nella sezione Schemas.
    @Bean
    OpenApiCustomizer requestSchemas() {
        return api -> {
            var converters = ModelConverters.getInstance(true);
            var components = api.getComponents();
            converters.read(CitySearchRequest.class).forEach(components::addSchemas);
            converters.read(ForecastRequest.class).forEach(components::addSchemas);
        };
    }
}
