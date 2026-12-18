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
import snow from "@iconify-icons/meteocons/snow-fill";
import { condition } from "./weather";

// Le gocce restano visibili anche se il browser sospende le animazioni SVG.
const rain = {
  ...cloud,
  body: `<g transform="translate(0 -32)">${cloud.body}</g>
    <path d="M194 356l-23 45 M243 368l-35 68 M292 356l-23 45 M341 368l-35 68"
      fill="none" stroke="#159fe8" stroke-width="23" stroke-linecap="round"/>`,
};

function iconFor(code: number, day: number) {
  if (code === 0) return day ? sun : moon;
  if (code < 3) return day ? partlyDay : partlyNight;
  if (code === 3) return cloudy;
  if (code < 50) return day ? fogDay : fogNight;
  if (code >= 95) return storm;
  if (code >= 85 || (code >= 71 && code <= 77)) return snow;
  return rain;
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
      <Icon icon={iconFor(code, day)} width={size} />
    </span>
  );
}
