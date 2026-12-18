import { afterEach, describe, expect, it, vi } from "vitest";
import {
  cities,
  errorMessage,
  forecast,
  getData,
  rome,
  type Weather,
} from "./weather";

// Dati simulati: l'ora corrente cade a metà della prima fascia disponibile.
function sampleForecast(): Weather {
  const hours = Array.from(
    { length: 24 },
    (_, hour) => `2026-01-01T${String(hour).padStart(2, "0")}:00`,
  );
  const days = Array.from({ length: 7 }, (_, day) => `2026-01-0${day + 1}`);

  return {
    current: {
      time: "2026-01-01T00:30",
      temperature_2m: -1,
      relative_humidity_2m: 100,
      apparent_temperature: -2,
      is_day: 0,
      weather_code: 45,
      wind_speed_10m: 0,
      surface_pressure: 1013,
    },
    hourly: {
      time: hours,
      temperature_2m: hours.map(() => -1),
      is_day: hours.map(() => 0),
      weather_code: hours.map(() => 45),
      precipitation_probability: hours.map(() => null),
    },
    daily: {
      time: days,
      temperature_2m_max: days.map(() => 2),
      temperature_2m_min: days.map(() => -3),
      weather_code: days.map(() => 45),
      sunrise: days.map(() => null),
      sunset: days.map(() => null),
      precipitation_probability_max: days.map(() => null),
      uv_index_max: days.map(() => null),
    },
  };
}

describe("Contratto delle risposte meteo", () => {
  it("accetta la ricerca vuota, i campi facoltativi e l'id 0 del GPS", () => {
    expect(cities.parse([])).toEqual([]);
    const city = { ...rome, id: 0, country: null, admin1: undefined };
    expect(cities.parse([city])).toEqual([city]);
    expect(cities.safeParse([{ ...rome, id: 1.5 }]).success).toBe(false);
  });

  it("accetta 24 ore dall'ora corrente, temperature negative e dati nullable", () => {
    const data = sampleForecast();
    expect(forecast.parse(data)).toEqual(data);
  });

  it.each([
    { is_day: 2 },
    { relative_humidity_2m: 101 },
    { wind_speed_10m: -1 },
    { weather_code: 1.5 },
    { weather_code: 100 },
    { time: "2026-02-30T12:00" },
  ])("rifiuta valori correnti non validi %j", (change) => {
    const data = sampleForecast();
    expect(
      forecast.safeParse({ ...data, current: { ...data.current, ...change } })
        .success,
    ).toBe(false);
  });

  it.each(["2025-12-31T23:00", "2026-01-01T01:00"])(
    "rifiuta l'ora assente o con meno di 24 fasce disponibili da %s",
    (time) => {
      const data = sampleForecast();
      data.current.time = time;
      expect(forecast.safeParse(data).success).toBe(false);
    },
  );

  it("rifiuta una serie oraria o giornaliera disallineata", () => {
    const data = sampleForecast();
    const hourly = { ...data.hourly, precipitation_probability: [] };
    const daily = { ...data.daily, sunset: data.daily.sunset.slice(1) };
    expect(forecast.safeParse({ ...data, hourly }).success).toBe(false);
    expect(forecast.safeParse({ ...data, daily }).success).toBe(false);
  });

  it("richiede sette giorni anche se le serie hanno la stessa lunghezza", () => {
    const data = sampleForecast();
    for (const values of Object.values(data.daily)) values.pop();
    expect(forecast.safeParse(data).success).toBe(false);
  });

  it("controlla anche gli elementi delle serie", () => {
    const data = sampleForecast();
    data.hourly.precipitation_probability[0] = -1;
    data.daily.uv_index_max[0] = -1;
    data.daily.sunrise[0] = "alba";
    data.daily.time[1] = "2026-13-01";
    const result = forecast.safeParse(data);
    expect(result.error?.issues.map((issue) => issue.path.join("."))).toEqual(
      expect.arrayContaining([
        "hourly.precipitation_probability.0",
        "daily.uv_index_max.0",
        "daily.sunrise.0",
        "daily.time.1",
      ]),
    );
  });
});

describe("Errori HTTP", () => {
  afterEach(() => vi.unstubAllGlobals());

  async function messageFor(response: Response) {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(response));
    return getData("forecast", forecast, new AbortController().signal).catch(
      (cause: unknown) => errorMessage(cause, "Servizio non disponibile"),
    );
  }

  it("mostra tutti i messaggi per campo del 400", async () => {
    const response = Response.json(
      {
        title: "Bad Request",
        status: 400,
        detail: "Parametri non validi",
        instance: "/api/forecast",
        errors: {
          latitude: ["Latitudine errata"],
          longitude: ["Longitudine errata"],
        },
      },
      { status: 400 },
    );
    expect(await messageFor(response)).toBe(
      "Latitudine errata · Longitudine errata",
    );
  });

  it.each([404, 502, 503])(
    "mostra il dettaglio del problema %i",
    async (status) => {
      const response = Response.json(
        {
          title: "Errore",
          status,
          detail: "Messaggio del servizio",
          instance: "/api/forecast",
        },
        { status },
      );
      expect(await messageFor(response)).toBe("Messaggio del servizio");
    },
  );

  it("usa il messaggio generico per HTML o status incoerente", async () => {
    const html = new Response("<html>Proxy</html>", { status: 502 });
    const invalid = Response.json(
      {
        title: "Errore",
        status: 400,
        detail: "Errato",
        instance: "/api/forecast",
      },
      { status: 502 },
    );
    expect(await messageFor(html)).toBe("Servizio non disponibile");
    expect(await messageFor(invalid)).toBe("Servizio non disponibile");
  });

  it("non passa dati incompleti alla dashboard anche con HTTP 200", async () => {
    expect(await messageFor(Response.json({}))).toContain("Dati incompleti");
  });
});
