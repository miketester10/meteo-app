package it.aria.meteo;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(ErrorPageTest.FailingController.class)
class ErrorPageTest {

    // Queste rotte esistono soltanto nel contesto di test.
    @RestController
    static class FailingController {
        @GetMapping("/test-richiesta")
        public void request(@RequestParam("id") int id) {}

        @GetMapping("/test-guasto")
        public void fail() {
            throw new IllegalStateException("Dettaglio riservato");
        }
    }

    @ParameterizedTest
    @CsvSource({
        "/test-richiesta,400,Richiesta non valida",
        "/pagina-inesistente,404,Richiesta non valida",
        "/test-guasto,500,Servizio temporaneamente non disponibile"
    })
    void servesErrorPage(String path, int status, String title, @LocalServerPort int port)
            throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .header("Accept", "text/html").build();
        var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(response.body()).contains(title, "Torna alle previsioni")
            .doesNotContain("Whitelabel", "Dettaglio riservato");
    }
}
