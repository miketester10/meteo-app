import { z } from "zod";

export const cities = z.array(
  z.object({
    id: z.int().nonnegative(),
    name: z.string().trim().min(1),
    admin1: z.string().nullish(),
    country: z.string().nullish(),
    latitude: z.number().min(-90).max(90),
    longitude: z.number().min(-180).max(180),
  }),
);

export type City = z.infer<typeof cities>[number];

export const rome: City = {
  id: 3169070,
  name: "Roma",
  country: "Italia",
  admin1: "Lazio",
  latitude: 41.89193,
  longitude: 12.51133,
};

const percentage = z.int().min(0).max(100);
const weatherCode = z.int().min(0).max(99);
const isDay = z.literal([0, 1]);
const localTime = z.iso.datetime({ local: true, precision: -1 });
export const displayedHours = 24;

// La dashboard legge tutte le serie allo stesso indice di time.
function alignedSeries(series: { time: string[] } & Record<string, unknown[]>) {
  return Object.values(series).every(
    (values) => values.length === series.time.length,
  );
}

// L'orario corrente può includere i minuti, mentre le previsioni partono dall'ora intera.
export function currentHourIndex(times: string[], currentTime: string) {
  return times.findIndex(
    (time) => time.slice(0, 13) === currentTime.slice(0, 13),
  );
}

const hourly = z
  .object({
    time: z.array(localTime),
    temperature_2m: z.array(z.number()),
    is_day: z.array(isDay),
    weather_code: z.array(weatherCode),
    precipitation_probability: z.array(percentage.nullable()),
  })
  .refine(alignedSeries, "Le serie orarie hanno lunghezze diverse");

const daily = z
  .object({
    time: z.array(z.iso.date()).length(7),
    temperature_2m_max: z.array(z.number()),
    temperature_2m_min: z.array(z.number()),
    weather_code: z.array(weatherCode),
    sunrise: z.array(localTime.nullable()),
    sunset: z.array(localTime.nullable()),
    precipitation_probability_max: z.array(percentage.nullable()),
    uv_index_max: z.array(z.number().nonnegative().nullable()),
  })
  .refine(alignedSeries, "Le serie giornaliere hanno lunghezze diverse");

export const forecast = z
  .object({
    current: z.object({
      time: localTime,
      temperature_2m: z.number(),
      relative_humidity_2m: percentage,
      apparent_temperature: z.number(),
      weather_code: weatherCode,
      is_day: isDay,
      wind_speed_10m: z.number().nonnegative(),
      surface_pressure: z.number(),
    }),
    hourly,
    daily,
  })
  .refine(({ current, hourly }) => {
    const start = currentHourIndex(hourly.time, current.time);
    return start >= 0 && start + displayedHours <= hourly.time.length;
  }, "Previsioni insufficienti a partire dall’ora corrente");

export type Weather = z.infer<typeof forecast>;

export const apiError = z.object({
  type: z.string().optional(),
  title: z.string(),
  status: z.int().min(400).max(599),
  detail: z.string().trim().min(1),
  instance: z.string(),
  errors: z.record(z.string(), z.array(z.string())).optional(),
});

// Mostriamo solo messaggi verificati, mai HTML del proxy o dettagli tecnici di Zod.
class WeatherError extends Error {}

export function errorMessage(error: unknown, fallback: string) {
  return error instanceof WeatherError ? error.message : fallback;
}

export async function getData<T>(
  path: string,
  schema: z.ZodType<T>,
  signal: AbortSignal,
) {
  const response = await fetch("/api/" + path, { signal });
  const body: unknown = await response.json().catch(() => undefined);

  if (!response.ok) {
    const problem = apiError.safeParse(body);
    if (!problem.success || problem.data.status !== response.status) {
      throw new Error("Risposta di errore non riconosciuta");
    }

    const messages = Object.values(problem.data.errors ?? {}).flat();
    throw new WeatherError(messages.join(" · ") || problem.data.detail);
  }

  const result = schema.safeParse(body);
  if (!result.success) {
    throw new WeatherError("Dati incompleti o non validi. Riprova tra poco.");
  }
  return result.data;
}

export function degrees(value: number, unit: string) {
  return Math.round(unit === "°F" ? value * 1.8 + 32 : value) + "°";
}

// Usiamo la data locale del provider senza convertirla nel fuso del browser.
export function dateLabel(time: string, short = false) {
  const date = new Date(time.slice(0, 10) + "T12:00:00Z");
  const label = date.toLocaleDateString("it-IT", {
    weekday: "long",
    day: "numeric",
    month: short ? "short" : "long",
    timeZone: "UTC",
  });
  return label[0].toUpperCase() + label.slice(1);
}

export function condition(code: number) {
  if (code === 0) return "Sereno";
  if (code === 1) return "Poco nuvoloso";
  if (code === 2) return "Parzialmente nuvoloso";
  if (code === 3) return "Nuvoloso";
  if (code === 45 || code === 48) return "Nebbia";
  if (code >= 95) return "Temporale";
  if (code >= 85 || (code >= 71 && code <= 77)) return "Neve";
  if (code >= 80) return "Rovesci";
  if (code >= 61) return "Pioggia";
  return "Pioviggine";
}
