import { Icon } from "@iconify/react";
import sun from "@iconify-icons/meteocons/clear-day-fill";
import moon from "@iconify-icons/meteocons/clear-night-fill";
import partlyDay from "@iconify-icons/meteocons/partly-cloudy-day-fill";
import partlyNight from "@iconify-icons/meteocons/partly-cloudy-night-fill";
import cloudy from "@iconify-icons/meteocons/overcast-fill";
import fogDay from "@iconify-icons/meteocons/fog-day-fill";
import fogNight from "@iconify-icons/meteocons/fog-night-fill";
import drizzle from "@iconify-icons/meteocons/drizzle-fill";
import nightDrizzle from "@iconify-icons/meteocons/partly-cloudy-night-drizzle-fill";
import rain from "@iconify-icons/meteocons/rain-fill";
import nightRain from "@iconify-icons/meteocons/partly-cloudy-night-rain-fill";
import snow from "@iconify-icons/meteocons/snow-fill";
import nightSnow from "@iconify-icons/meteocons/partly-cloudy-night-snow-fill";
import storm from "@iconify-icons/meteocons/thunderstorms-fill";
import nightStorm from "@iconify-icons/meteocons/thunderstorms-night-fill";
import { condition } from "./weather";

// Meteocons nasconde le precipitazioni finché non parte l'animazione.
// Prepariamo una sola volta le icone statiche, mantenendo le sfumature originali.
function staticIcon(icon: typeof sun) {
  return {
    ...icon,
    body: icon.body
      .replace(/<animate(?:Transform)?\b[^>]*\/>/g, "")
      .replaceAll(' opacity="0"', ""),
  };
}

function variants(day: typeof sun, night = day) {
  return { day: staticIcon(day), night: staticIcon(night) };
}

const partly = variants(partlyDay, partlyNight);
const showers = variants(rain, nightRain);
const icons = {
  Sereno: variants(sun, moon),
  "Poco nuvoloso": partly,
  "Parzialmente nuvoloso": partly,
  Nuvoloso: variants(cloudy),
  Nebbia: variants(fogDay, fogNight),
  Pioviggine: variants(drizzle, nightDrizzle),
  Pioggia: showers,
  Rovesci: showers,
  Neve: variants(snow, nightSnow),
  Temporale: variants(storm, nightStorm),
};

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
  const icon = icons[label][day ? "day" : "night"];
  return (
    <span className="symbol" role="img" aria-label={label} title={label}>
      <Icon ssr icon={icon} width={size} />
    </span>
  );
}
