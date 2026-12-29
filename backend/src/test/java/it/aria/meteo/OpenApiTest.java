package it.aria.meteo;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OpenApiTest {

    @Test
    void exposesParametersResponsesAndSchemas(@LocalServerPort int port) {
        // Verifichiamo il documento che Swagger UI legge davvero senza chiamare Open-Meteo.
        var document = RestClient.create("http://localhost:" + port)
            .get()
            .uri("/v3/api-docs")
            .retrieve()
            .body(JsonNode.class);

        var paths = document.path("paths");
        for (String endpoint : List.of("/api/cities", "/api/forecast")) {
            var operation = paths.path(endpoint).path("get");
            assertThat(operation.path("responses").propertyNames()).containsExactlyInAnyOrder(
                "200",
                "400",
                "429",
                "502",
                "503"
            );

            var errorSchema = operation.at("/responses/400/content/application~1problem+json/schema");
            assertThat(errorSchema.path("$ref").asString()).isEqualTo("#/components/schemas/ValidationProblemDetail");

            for (String status : List.of("429", "502", "503")) {
                var response = operation.path("responses").path(status);
                var examples = response.at("/content/application~1problem+json/examples");
                String expectedDetail = switch (status) {
                    case "429" -> "Troppe richieste al servizio meteo, riprova più tardi";
                    case "502" -> "Risposta del servizio esterno non valida";
                    default -> "Servizio esterno irraggiungibile";
                };
                assertThat(examples.values()).isNotEmpty().allSatisfy(example ->
                    assertThat(example.at("/value/detail").asString()).isEqualTo(expectedDetail)
                );
                assertThat(response.at("/content/application~1problem+json/schema/$ref").asString())
                    .isEqualTo("#/components/schemas/ProblemDetail");
            }

            var parameters = operation.path("parameters");
            // @ParameterObject espande i DTO di ingresso in singoli parametri della query.
            var expectedNames = endpoint.equals("/api/cities")
                ? List.of("name") : List.of("latitude", "longitude");
            var parameterNames = new ArrayList<String>();
            for (var parameter : parameters) {
                parameterNames.add(parameter.path("name").asString());
                assertThat(parameter.path("in").asString()).isEqualTo("query");
                assertThat(parameter.path("required").asBoolean()).isTrue();
            }
            assertThat(parameterNames).containsExactlyInAnyOrderElementsOf(expectedNames);
        }

        // Il primo "properties" è la sezione OpenAPI che elenca i campi del JSON.
        // Al suo interno non deve esserci un secondo campo chiamato "properties".
        assertThat(document.at("/components/schemas/ProblemDetail/properties").propertyNames())
            .containsExactlyInAnyOrder("type", "status", "title", "detail", "instance");

        var validation = document.at("/components/schemas/ValidationProblemDetail");
        assertThat(validation.path("properties").propertyNames())
            .containsExactlyInAnyOrder("type", "status", "title", "detail", "instance", "errors");
        var messages = validation.at("/properties/errors/additionalProperties");
        assertThat(messages.path("type").asString()).isEqualTo("array");
        assertThat(messages.at("/items/type").asString()).isEqualTo("string");

        // Gli schemi riutilizzabili descrivono le risposte; i DTO di ingresso sono già verificati sopra.
        assertThat(document.at("/components/schemas").propertyNames()).contains(
            "City",
            "Forecast",
            "Current",
            "Daily",
            "Hourly",
            "ValidationProblemDetail",
            "ProblemDetail"
        );
    }
}
