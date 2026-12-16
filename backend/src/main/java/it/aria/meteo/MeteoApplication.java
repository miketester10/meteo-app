package it.aria.meteo;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@OpenAPIDefinition(
    info = @Info(
        title = "Aria – API meteo",
        version = "1.0.0",
        description = "Cerca una città, poi usa le coordinate del risultato per ottenere le previsioni locali. Tutti i parametri sono nella query."
    )
)
@SpringBootApplication
public class MeteoApplication {

    public static void main(String[] args) {
        SpringApplication.run(MeteoApplication.class, args);
    }
}
