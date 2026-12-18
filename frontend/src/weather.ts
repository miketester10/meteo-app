import { z } from "zod";

export const cities = z.array(
  z.object({
    id: z.number(),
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

// La dashboard legge le misure obbligatorie allo stesso indice della data.
const numbers = z.array(z.number()).nonempty();

export const forecast = z.object({
  current: z.object({
    time: z.string(),
    temperature_2m: z.number(),
    relative_humidity_2m: z.number(),
    apparent_temperature: z.number(),
    weather_code: z.number(),
    is_day: z.number(),
    wind_speed_10m: z.number(),
    surface_pressure: z.number(),
  }),

  hourly: z.object({
    time: z.array(z.string()).nonempty(),
    temperature_2m: numbers,
    is_day: numbers,
    weather_code: numbers,
    precipitation_probability: z.array(z.number().nullable()),
  }).refine(({ time, temperature_2m, is_day, weather_code }) =>
    [temperature_2m, is_day, weather_code].every(values => values.length === time.length),
  ),

  daily: z.object({
    time: z.array(z.string()).nonempty(),
    temperature_2m_max: numbers,
    temperature_2m_min: numbers,
    weather_code: numbers,
    sunrise: z.array(z.string().nullable()),
    sunset: z.array(z.string().nullable()),
    precipitation_probability_max: z.array(z.number().nullable()),
    uv_index_max: z.array(z.number().nullable()),
  }).refine(({ time, temperature_2m_min, temperature_2m_max, weather_code }) =>
    [temperature_2m_min, temperature_2m_max, weather_code].every(values => values.length === time.length),
  ),
});

export type Weather = z.infer<typeof forecast>;

export async function getData<T>(
  path: string,
  schema: z.ZodType<T>,
  signal: AbortSignal,
) {
  const response = await fetch("/api/" + path, { signal });
  if (!response.ok) throw new Error("Dati non disponibili");
  return schema.parse(await response.json());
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
