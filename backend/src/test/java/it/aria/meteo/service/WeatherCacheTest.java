package it.aria.meteo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

// La cache funziona solo tramite il proxy di Spring, quindi questo test
// avvia il contesto completo e sostituisce il RestClient con un mock:
// se la seconda chiamata non raggiunge il mock, è arrivata dalla cache.
@SpringBootTest
class WeatherCacheTest {

    private static final RestClient.Builder BUILDER = RestClient.builder();
    private static final MockRestServiceServer SERVER =
            MockRestServiceServer.bindTo(BUILDER).build();

    @TestConfiguration
    static class MockClientConfig {

        @Bean
        @Primary
        RestClient mockWeatherClient() {
            return BUILDER.build();
        }
    }

    @Autowired
    private WeatherService service;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void clearCachesAndExpectations() {
        cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
        SERVER.reset();
    }

    @Test
    void nearbyCoordinatesShareOneForecastCall() {
        // Prepariamo una sola risposta attesa: il finto provider si aspetta
        // di essere chiamato una sola volta e quell'unica risposta viene
        // consumata dalla prima forecast. Alla seconda, o interviene la
        // cache e il provider non viene chiamato, oppure il provider viene
        // chiamato senza risposte preparate e il test fallisce.
        SERVER.expect(requestTo(Matchers.startsWith("https://api.open-meteo.com/v1/forecast?")))
                .andRespond(withSuccess(
                        WeatherTestData.FORECAST_JSON,
                        MediaType.APPLICATION_JSON
                ));

        var first = service.forecast(41.89193, 12.51133);
        var second = service.forecast(41.89400, 12.51400);

        assertEquals(first, second);
        SERVER.verify();
    }

    @Test
    void normalizedCitySearchSharesOneCall() {
        // Stesso meccanismo del test sopra: una sola risposta attesa,
        // consumata dalla prima ricerca. Alla seconda, o interviene la
        // cache oppure il test fallisce. L'URL atteso verifica anche che
        // il provider riceva il nome già normalizzato: " ROMA " diventa
        // name=roma, non il valore originale con spazi e maiuscole.
        SERVER.expect(requestTo(
                        "https://geocoding-api.open-meteo.com/v1/search?name=roma&language=it&count=6"))
                .andRespond(withSuccess(
                        WeatherTestData.ROME_SEARCH_JSON,
                        MediaType.APPLICATION_JSON
                ));

        var first = service.search(" ROMA ");
        var second = service.search("roma");

        assertEquals(first, second);
        SERVER.verify();
    }

}
