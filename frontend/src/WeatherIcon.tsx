import {
  Cloud,
  CloudDrizzle,
  CloudFog,
  CloudLightning,
  CloudMoon,
  CloudMoonRain,
  CloudRain,
  CloudSnow,
  CloudSun,
  Moon,
  Snowflake,
  Sun,
  type LucideIcon,
} from "lucide-react";
import { condition } from "./weather";

// Le icone statiche di Lucide restano visibili anche se Safari sospende le animazioni.
// Usiamo la stessa condizione della dashboard per evitare due classificazioni diverse.
function iconFor(code: number, day: boolean): LucideIcon {
  switch (condition(code)) {
    case "Sereno":
      return day ? Sun : Moon;
    case "Poco nuvoloso":
    case "Parzialmente nuvoloso":
      return day ? CloudSun : CloudMoon;
    case "Nuvoloso":
      return Cloud;
    case "Nebbia":
      return CloudFog;
    case "Pioviggine":
      return day ? CloudDrizzle : CloudMoonRain;
    case "Pioggia":
    case "Rovesci":
      return day ? CloudRain : CloudMoonRain;
    case "Neve":
      // I codici 85 e 86 indicano rovesci di neve.
      return code === 85 || code === 86 ? CloudSnow : Snowflake;
    case "Temporale":
      return CloudLightning;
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
  const Icon = iconFor(code, Boolean(day));
  return (
    <span className="symbol" role="img" aria-label={label} title={label}>
      <Icon size={size} strokeWidth={1.6} aria-hidden="true" />
    </span>
  );
}
