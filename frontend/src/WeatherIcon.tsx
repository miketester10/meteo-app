import spriteUrl from "./weather-icons.svg?no-inline";
import { Icon } from "@iconify/react";
import sun from "@iconify-icons/meteocons/clear-day-fill";
import moon from "@iconify-icons/meteocons/clear-night-fill";
import cloudy from "@iconify-icons/meteocons/overcast-fill";
import fogDay from "@iconify-icons/meteocons/fog-day-fill";
import fogNight from "@iconify-icons/meteocons/fog-night-fill";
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

function artwork(name: string) {
  return { day: name, night: name + "-night" };
}

const partly = artwork("partly");
const showers = artwork("rain");
const snowShowers = artwork("snow-showers");
const icons = {
  Sereno: variants(sun, moon),
  "Poco nuvoloso": partly,
  "Parzialmente nuvoloso": partly,
  Nuvoloso: variants(cloudy),
  Nebbia: variants(fogDay, fogNight),
  Pioviggine: artwork("drizzle"),
  Pioggia: showers,
  Rovesci: showers,
  Neve: { day: "snow", night: "snow" },
  Temporale: artwork("storm"),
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
  const pair = code === 85 || code === 86 ? snowShowers : icons[label];
  const icon = pair[day ? "day" : "night"];
  return (
    <span className="symbol" role="img" aria-label={label} title={label}>
      {typeof icon === "string" ? (
        <svg width={size} height={size} viewBox="0 0 48 48" aria-hidden="true">
          <use href={`${spriteUrl}#${icon}`} />
        </svg>
      ) : (
        <Icon ssr icon={icon} width={size} />
      )}
    </span>
  );
}
