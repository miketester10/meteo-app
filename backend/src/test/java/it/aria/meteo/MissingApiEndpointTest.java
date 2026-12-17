package it.aria.meteo;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MissingApiEndpointTest {

    @ParameterizedTest
    @ValueSource(strings = {"text/html", "application/json", "*/*"})
    void missingEndpointAlwaysReturnsJson(String accept, @LocalServerPort int port) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/inesistente"))
            .header("Accept", accept).build();
        var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.headers().firstValue("Content-Type").orElseThrow())
            .startsWith("application/problem+json");
        var body = new JsonMapper().readTree(response.body());
        assertThat(body.path("status").asInt()).isEqualTo(404);
        assertThat(body.path("instance").asString()).isEqualTo("/api/inesistente");
        assertThat(body.path("detail").asString()).isEqualTo("Endpoint API inesistente");
    }
}
