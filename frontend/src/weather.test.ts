import { describe, expect, it } from "vitest";
import { condition, dateLabel, degrees, forecast } from "./weather";

describe("Previsioni", () => {
  it("mostra anche lo zero e converte prima di arrotondare", () => {
    expect(degrees(0, "°C")).toBe("0°");
    expect(degrees(-1.4, "°F")).toBe("29°");
  });

  it("mantiene la data locale anche a mezzanotte", () => {
    expect(dateLabel("2025-01-01T00:00")).toBe("Mercoledì 1 gennaio");
  });

  it.each([
    [0, "Sereno"],
    [45, "Nebbia"],
    [85, "Neve"],
    [95, "Temporale"],
  ] as const)("interpreta il codice %i", (code, label) => {
    expect(condition(code)).toBe(label);
  });
});

describe("Serie meteo", () => {
  it("rifiuta una temperatura oraria mancante", () => {
    const hourly = {
      time: ["2026-01-01T10:00", "2026-01-01T11:00"],
      temperature_2m: [0, 1],
      is_day: [1, 1],
      weather_code: [0, 3],
      precipitation_probability: [null, 0],
    };
    expect(forecast.shape.hourly.safeParse(hourly).success).toBe(true);
    hourly.temperature_2m.pop();
    expect(forecast.shape.hourly.safeParse(hourly).success).toBe(false);
  });

  it("accetta dati opzionali nulli e rifiuta massime senza data", () => {
    const daily = {
      time: ["2026-01-01"],
      temperature_2m_min: [0],
      temperature_2m_max: [5],
      weather_code: [3],
      sunrise: [null],
      sunset: [null],
      precipitation_probability_max: [null],
      uv_index_max: [null],
    };
    expect(forecast.shape.daily.safeParse(daily).success).toBe(true);
    daily.temperature_2m_max.push(7);
    expect(forecast.shape.daily.safeParse(daily).success).toBe(false);
  });
});
