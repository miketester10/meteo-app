package it.aria.meteo;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class Utf8ResponseTest {
    @Test
    void validationProblemDeclaresUtf8(@LocalServerPort int port) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/forecast"))
            .header("Accept", "text/html").build();
        var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofByteArray());
        var type = MediaType.parseMediaType(response.headers().firstValue("Content-Type").orElseThrow());

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(type.isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
        assertThat(type.getCharset()).isEqualTo(StandardCharsets.UTF_8);
        assertThat(new String(response.body(), StandardCharsets.UTF_8))
            .contains("Uno o più parametri non sono validi", "La latitudine è obbligatoria");
    }
}
