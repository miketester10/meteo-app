package it.aria.meteo.service;

import it.aria.meteo.constants.OpenMeteoFields;
import it.aria.meteo.dto.City;
import it.aria.meteo.dto.Forecast;
import java.math.BigDecimal;
import java.math.RoundingMode;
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

    private record SearchResult(List<City> results) {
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

        // Il contratto è del backend: restituiamo 200 solo con una previsione
        // completa. Se il provider manda dati incompleti, l'eccezione diventa
        // un 502 e la risposta malformata non entra in cache.
        validateForecast(response);

        return response;
    }

    private void validateForecast(Forecast response) {
        if (response.current() == null
                || response.hourly() == null
                || response.daily() == null) {
            throw incompleteForecast();
        }

        validateCurrent(response.current());
        validateHourly(response.hourly());
        validateDaily(response.daily());
    }

    private void validateCurrent(Forecast.Current current) {
        if (current.time() == null
                || current.time().isBlank()
                || current.temperature_2m() == null
                || current.relative_humidity_2m() == null
                || current.apparent_temperature() == null
                || current.is_day() == null
                || current.weather_code() == null
                || current.wind_speed_10m() == null
                || current.surface_pressure() == null) {
            throw incompleteForecast();
        }

        if (!Double.isFinite(current.temperature_2m())
                || !Double.isFinite(current.apparent_temperature())
                || !Double.isFinite(current.wind_speed_10m())
                || !Double.isFinite(current.surface_pressure())
                || current.relative_humidity_2m() < 0
                || current.relative_humidity_2m() > 100
                || (current.is_day() != 0 && current.is_day() != 1)
                || current.weather_code() < 0
                || current.weather_code() > 99
                || current.wind_speed_10m() < 0
                || current.surface_pressure() <= 0) {
            throw incompleteForecast();
        }
    }

    private void validateHourly(Forecast.Hourly hourly) {
        int hours = requireSeries(hourly.time(), true);
        requireSameSize(hours, hourly.temperature_2m(), true);
        requireSameSize(hours, hourly.weather_code(), true);
        requireSameSize(hours, hourly.is_day(), true);
        // La probabilità di precipitazioni può legittimamente essere null
        // per alcune ore: la serie deve esserci, i singoli valori no.
        requireSameSize(hours, hourly.precipitation_probability(), false);

        if (hourly.time().stream().anyMatch(time -> time.isBlank())
                || hourly.temperature_2m().stream().anyMatch(value -> !Double.isFinite(value))
                || hourly.weather_code().stream().anyMatch(code -> code < 0 || code > 99)
                || hourly.is_day().stream().anyMatch(value -> value != 0 && value != 1)
                || hourly.precipitation_probability().stream()
                        .anyMatch(value -> value != null && (value < 0 || value > 100))) {
            throw incompleteForecast();
        }
    }

    private void validateDaily(Forecast.Daily daily) {
        int days = requireSeries(daily.time(), true);
        requireSameSize(days, daily.weather_code(), true);
        requireSameSize(days, daily.temperature_2m_max(), true);
        requireSameSize(days, daily.temperature_2m_min(), true);
        // Alba, tramonto, probabilità e UV possono mancare per singoli
        // giorni, ma le serie devono comunque essere presenti e allineate.
        requireSameSize(days, daily.sunrise(), false);
        requireSameSize(days, daily.sunset(), false);
        requireSameSize(days, daily.precipitation_probability_max(), false);
        requireSameSize(days, daily.uv_index_max(), false);

        if (daily.time().stream().anyMatch(date -> date.isBlank())
                || daily.weather_code().stream().anyMatch(code -> code < 0 || code > 99)
                || daily.temperature_2m_max().stream().anyMatch(value -> !Double.isFinite(value))
                || daily.temperature_2m_min().stream().anyMatch(value -> !Double.isFinite(value))
                || daily.precipitation_probability_max().stream()
                        .anyMatch(value -> value != null && (value < 0 || value > 100))
                || daily.uv_index_max().stream()
                        .anyMatch(value -> value != null && (!Double.isFinite(value) || value < 0))) {
            throw incompleteForecast();
        }
    }

    private int requireSeries(List<?> values, boolean requiredValues) {
        if (values == null
                || values.isEmpty()
                || (requiredValues && values.stream().anyMatch(value -> value == null))) {
            throw incompleteForecast();
        }
        return values.size();
    }

    private void requireSameSize(int expectedSize, List<?> values, boolean requiredValues) {
        if (requireSeries(values, requiredValues) != expectedSize) {
            throw incompleteForecast();
        }
    }

    private RestClientException incompleteForecast() {
        return new RestClientException("Previsioni incomplete");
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
