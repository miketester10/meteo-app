package it.aria.meteo.service;

// Dati finti condivisi dai test che simulano le risposte di Open-Meteo.
// Stanno qui una volta sola, invece di essere ricopiati in ogni test.
final class WeatherTestData {

    // Risposta completa minima: una sola ora e un solo giorno bastano per
    // verificare il contratto del backend senza copiare 24 ore di dati.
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
              "hourly": {
                "time": ["2026-01-01T12:00"],
                "temperature_2m": [12.5],
                "weather_code": [0],
                "is_day": [1],
                "precipitation_probability": [10]
              },
              "daily": {
                "time": ["2026-01-01"],
                "weather_code": [0],
                "temperature_2m_max": [15.0],
                "temperature_2m_min": [5.0],
                "sunrise": ["2026-01-01T07:30"],
                "sunset": ["2026-01-01T17:00"],
                "precipitation_probability_max": [10],
                "uv_index_max": [2.0]
              }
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
