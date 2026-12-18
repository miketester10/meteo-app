import { Icon } from "@iconify/react";
import sun from "@iconify-icons/meteocons/clear-day-fill";
import moon from "@iconify-icons/meteocons/clear-night-fill";
import partlyDay from "@iconify-icons/meteocons/partly-cloudy-day-fill";
import partlyNight from "@iconify-icons/meteocons/partly-cloudy-night-fill";
import cloudy from "@iconify-icons/meteocons/overcast-fill";
import fogDay from "@iconify-icons/meteocons/fog-day-fill";
import fogNight from "@iconify-icons/meteocons/fog-night-fill";
import cloud from "@iconify-icons/meteocons/cloudy-fill";
import storm from "@iconify-icons/meteocons/thunderstorms-fill";
import { condition } from "./weather";

// Le precipitazioni restano visibili anche quando il browser sospende le animazioni.
const drops = `<path d="M194 356l-23 45 M243 368l-35 68 M292 356l-23 45 M341 368l-35 68"
  fill="none" stroke="#159fe8" stroke-width="23" stroke-linecap="round"/>`;
const flakes = `<path d="M170 357v62 m-27-46 54 30 m-54 0 54-30
  M256 383v62 m-27-46 54 30 m-54 0 54-30 M342 357v62 m-27-46 54 30 m-54 0 54-30"
  fill="none" stroke="#38bdf8" stroke-width="16" stroke-linecap="round"/>`;

function precipitation(symbol: string, night = false) {
  const crescent = night
    ? '<path fill="#ffe59a" d="M350 54a94 94 0 1 0 102 112A98 98 0 0 1 350 54Z"/>'
    : "";
  return {
    ...cloud,
    body: `${crescent}<g transform="translate(0 -32)">${cloud.body}</g>${symbol}`,
  };
}

const rain = precipitation(drops);
const nightRain = precipitation(drops, true);
const snow = precipitation(flakes);
const nightSnow = precipitation(flakes, true);

function iconFor(code: number, day: number) {
  if (code === 0) return day ? sun : moon;
  if (code < 3) return day ? partlyDay : partlyNight;
  if (code === 3) return cloudy;
  if (code < 50) return day ? fogDay : fogNight;
  if (code >= 95) return storm;
  if (code >= 85 || (code >= 71 && code <= 77)) {
    return day ? snow : nightSnow;
  }
  return day ? rain : nightRain;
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
  return (
    <span
      className="symbol"
      role="img"
      aria-label={condition(code)}
      title={condition(code)}
    >
      <Icon ssr icon={iconFor(code, day)} width={size} />
    </span>
  );
}
