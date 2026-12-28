package it.aria.meteo.service;

import it.aria.meteo.constants.OpenMeteoFields;
import it.aria.meteo.dto.City;
import it.aria.meteo.dto.Forecast;
import java.math.BigDecimal;
import java.math.RoundingMode;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

@Service
@RequiredArgsConstructor
public class WeatherService {

    private final RestClient weatherClient;
    private final Validator validator;

    // results può mancare o essere vuoto: significa "nessuna città trovata".
    // @NotNull e @Valid riguardano le singole città, se la lista ne contiene.
    private record SearchResult(List<@Valid @NotNull City> results) {
    }

    // sync = true: con la cache vuota, una sola richiesta chiama il provider
    // e le altre aspettano la sua risposta invece di partire tutte insieme.
    // Le eccezioni non vengono cachate: se il provider è giù, la richiesta
    // successiva riprova davvero.
    @Cacheable(
        value = "cities",
        key = "T(it.aria.meteo.service.WeatherService).normalizeCityName(#name)",
        sync = true
    )
    public List<City> search(String name) {
        // Stesso nome normalizzato per chiave cache e provider:
        // " Roma ", "roma" e "ROMA" sono la stessa ricerca.
        String normalizedName = normalizeCityName(name);

        var response = weatherClient
                .get()
                .uri(
                        "https://geocoding-api.open-meteo.com/v1/search?name={name}&language=it&count=6",
                        normalizedName)
                .retrieve()
                .body(SearchResult.class);

        // Body assente: Geocoding è guasto, non è "nessuna città trovata".
        if (response == null) {
            throw new RestClientException("Risposta da Geocoding mancante");
        }

        // Geocoding omette results quando non trova località: lista vuota valida.
        // Se results c'è, ogni città deve rispettare le annotazioni di City;
        // altrimenti la risposta incompleta non viene restituita né cachata.
        if (!validator.validate(response).isEmpty()) {
            throw new RestClientException("Risultati Geocoding incompleti");
        }

        return response.results() == null ? List.of() : response.results();
    }

    @Cacheable(
        value = "forecast",
        key = "T(it.aria.meteo.service.WeatherService).forecastKey(#latitude, #longitude)",
        sync = true
    )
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

        // @Valid nel controller valida la richiesta, non la risposta del
        // provider: qui applichiamo le annotazioni di Forecast prima di
        // restituire o cachare dati incompleti.
        if (!validator.validate(response).isEmpty()) {
            throw new RestClientException("Previsioni incomplete");
        }

        return response;
    }

    // Chiave di cache sulla cella arrotondata: utenti vicini, stessa scheda.
    public static String forecastKey(double latitude, double longitude) {
        return roundToTwoDecimals(latitude) + ":" + roundToTwoDecimals(longitude);
    }

    // Normalizzazione unica per chiave cache e chiamata provider:
    // " Roma ", "roma" e "ROMA" sono la stessa ricerca e devono
    // condividere la stessa scheda. Locale.ROOT usa regole di minuscolo
    // neutre, indipendenti dalla lingua del server su cui gira l'app.
    public static String normalizeCityName(String name) {
        return name.strip().toLowerCase(Locale.ROOT);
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
    private static double roundToTwoDecimals(double value) {
        // BigDecimal.valueOf evita gli errori binari di new BigDecimal(double):
        // setScale tiene due decimali e arrotonda per eccesso da metà in su,
        // per esempio 41.895 diventa 41.90 e 41.89193 diventa 41.89.
        return BigDecimal.valueOf(value)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
