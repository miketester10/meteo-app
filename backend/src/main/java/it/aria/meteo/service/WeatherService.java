package it.aria.meteo.service;

import it.aria.meteo.constants.OpenMeteoFields;
import it.aria.meteo.dto.City;
import it.aria.meteo.dto.Forecast;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

@Service
@RequiredArgsConstructor
public class WeatherService {

    private final RestClient weatherClient;

    private record SearchResult(List<City> results) {
    }

    public List<City> search(String name) {
        var response = weatherClient
                .get()
                .uri(
                        "https://geocoding-api.open-meteo.com/v1/search?name={name}&language=it&count=6",
                        name)
                .retrieve()
                .body(SearchResult.class);

        // Body assente: Geocoding è guasto, non è "nessuna città trovata".
        if (response == null) {
            throw new RestClientException("Risposta da Geocoding mancante");
        }

        // Geocoding omette results quando non trova località: lista vuota valida.
        return response.results() == null ? List.of() : response.results();
    }

    public Forecast forecast(double latitude, double longitude) {
        // Arrotondiamo nel backend, non solo nel frontend: così la posizione
        // esatta non esce dal server nemmeno se un client manda coordinate
        // precise aggirando l'interfaccia.
        double roundedLatitude = roundToTwoDecimals(latitude);
        double roundedLongitude = roundToTwoDecimals(longitude);

        // Con timezone=auto le date sono locali alla città, anche per chi consulta
        // dall'estero.
        var uri = UriComponentsBuilder.fromUriString("https://api.open-meteo.com/v1/forecast")
                .queryParam("latitude", roundedLatitude)
                .queryParam("longitude", roundedLongitude)
                .queryParam("current", OpenMeteoFields.CURRENT)
                .queryParam("hourly", OpenMeteoFields.HOURLY)
                .queryParam("daily", OpenMeteoFields.DAILY)
                .queryParam("timezone", "auto")
                .build()
                .toUri();

        var response = weatherClient.get().uri(uri).retrieve().body(Forecast.class);

        // Body assente: Open-Meteo è guasto, non ha mandato nessuna previsione.
        if (response == null) {
            throw new RestClientException("Risposta da Open-Meteo mancante");
        }

        // Body presente ma incompleto: meglio un 502 qui che un 200 con null
        // che rompe il frontend.
        if (response.current() == null
                || response.hourly() == null
                || response.daily() == null) {
            throw new RestClientException("Previsioni incomplete");
        }

        return response;
    }

    /**
     * Arrotonda una coordinata a due decimali, cioè a circa un chilometro
     * di precisione: per il meteo è più che sufficiente, perché i modelli
     * di Open-Meteo lavorano su griglie di chilometri e non sul singolo metro.
     *
     * <p>L'arrotondamento avviene qui, nel backend, e non solo nel frontend:
     * così la posizione esatta dell'utente non esce mai dal nostro server,
     * nemmeno se un client manda coordinate precise aggirando l'interfaccia.
     * La stessa cella arrotondata farà anche da chiave per la cache, in modo
     * che utenti vicini condividano la stessa risposta.</p>
     */
    private double roundToTwoDecimals(double value) {
        // BigDecimal.valueOf evita gli errori binari di new BigDecimal(double):
        // setScale tiene due decimali e arrotonda per eccesso da metà in su,
        // per esempio 41.895 diventa 41.90 e 41.89193 diventa 41.89.
        return BigDecimal.valueOf(value)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
