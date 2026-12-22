package it.aria.meteo.service;

// Dati finti condivisi dai test che simulano le risposte di Open-Meteo.
// Stanno qui una volta sola, invece di essere ricopiati in ogni test.
final class WeatherTestData {

    // Current ha campi primitivi: il JSON deve contenerli tutti.
    static final String FORECAST_JSON = """
            {
              "current": {
                "time": "2026-01-01T12:00",
                "temperature_2m": 12.5,
                "relative_humidity_2m": 60,
                "apparent_temperature": 11.0,
                "is_day": 1,
                "weather_code": 0,
                "wind_speed_10m": 8.5,
                "surface_pressure": 1013.0
              },
              "hourly": {},
              "daily": {}
            }
            """;

    static final String ROME_SEARCH_JSON = """
            {"results": [{
              "id": 3169070,
              "name": "Roma",
              "admin1": "Lazio",
              "country": "Italia",
              "latitude": 41.89193,
              "longitude": 12.51133
            }]}
            """;

    private WeatherTestData() {
    }
}
