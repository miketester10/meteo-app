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

// Dati di prova ridotti a una sola ora. La probabilità può essere sconosciuta.
const hour = {
  time: ["2026-01-01T10:00"],
  temperature_2m: [12],
  weather_code: [2],
  is_day: [1],
  precipitation_probability: [null],
};

it("accetta una misura facoltativa nulla ma rifiuta serie orarie disallineate", () => {
  expect(forecast.shape.hourly.safeParse(hour).success).toBe(true);
  expect(
    forecast.shape.hourly.safeParse({ ...hour, is_day: [1, 0] }).success,
  ).toBe(false);
});

it("verifica che ogni giorno abbia i propri valori anche se facoltativi", () => {
  const day = {
    time: ["2026-01-01"],
    temperature_2m_max: [14],
    temperature_2m_min: [7],
    weather_code: [2],
    sunrise: [null],
    sunset: [null],
    precipitation_probability_max: [null],
    uv_index_max: [null],
  };
  expect(forecast.shape.daily.safeParse(day).success).toBe(true);
  expect(forecast.shape.daily.safeParse({ ...day, sunrise: [] }).success).toBe(
    false,
  );
});
