import sun from "./assets/meteo/sun.svg?no-inline";
import moon from "./assets/meteo/moon.svg?no-inline";
import partlyDay from "./assets/meteo/partly-day.svg?no-inline";
import partlyNight from "./assets/meteo/partly-night.svg?no-inline";
import cloudy from "./assets/meteo/cloudy.svg?no-inline";
import fog from "./assets/meteo/fog.svg?no-inline";
import drizzle from "./assets/meteo/drizzle.svg?no-inline";
import drizzleNight from "./assets/meteo/drizzle-night.svg?no-inline";
import rain from "./assets/meteo/rain.svg?no-inline";
import rainNight from "./assets/meteo/rain-night.svg?no-inline";
import snow from "./assets/meteo/snow.svg?no-inline";
import snowShowers from "./assets/meteo/snow-showers.svg?no-inline";
import snowShowersNight from "./assets/meteo/snow-showers-night.svg?no-inline";
import storm from "./assets/meteo/storm.svg?no-inline";
import stormNight from "./assets/meteo/storm-night.svg?no-inline";
import { condition } from "./weather";

// Le icone statiche di Aria restano visibili anche se Safari sospende le animazioni.
// Usiamo la stessa condizione della dashboard per evitare due classificazioni diverse.
function iconFor(code: number, day: boolean): string {
  switch (condition(code)) {
    case "Sereno":
      return day ? sun : moon;
    case "Poco nuvoloso":
    case "Parzialmente nuvoloso":
      return day ? partlyDay : partlyNight;
    case "Nuvoloso":
      return cloudy;
    case "Nebbia":
      return fog;
    case "Pioviggine":
      return day ? drizzle : drizzleNight;
    case "Pioggia":
    case "Rovesci":
      return day ? rain : rainNight;
    case "Neve":
      // I codici 85 e 86 indicano rovesci di neve.
      if (code === 85 || code === 86)
        return day ? snowShowers : snowShowersNight;
      return snow;
    case "Temporale":
      return day ? storm : stormNight;
  }
}

export function WeatherIcon({
  code,
  day = 1,
  size = 48,
}: {
  code: number;
  day?: number;
  size?: number;
}) {
  const label = condition(code);
  const icon = iconFor(code, Boolean(day));
  return (
    <span className="symbol" role="img" aria-label={label} title={label}>
      <img
        className={icon === snow ? "snowflake" : undefined}
        src={icon}
        width={size}
        height={size}
        alt=""
      />
    </span>
  );
}
