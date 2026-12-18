import { renderToStaticMarkup } from "react-dom/server";
import { expect, it } from "vitest";
import { WeatherIcon } from "./WeatherIcon";
import { condition } from "./weather";

const codes = [
  0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 71, 73, 75, 77,
  80, 81, 82, 85, 86, 95, 96, 99,
];

it.each(codes)("mostra un'icona statica per il codice %i", (code) => {
  const render = (day: number) =>
    renderToStaticMarkup(<WeatherIcon code={code} day={day} size={42} />);
  const day = render(1);
  const night = render(0);
  for (const svg of [day, night]) {
    expect(svg).toContain(`aria-label="${condition(code)}"`);
    expect(svg).toContain("<svg");
    expect(svg).not.toMatch(/<animate| opacity="0"/);
  }
  // Il cielo coperto è l'unica condizione senza variante notturna.
  const geometry = (svg: string) => svg.match(/ d="[^"]+"/g);
  if (code === 3) expect(geometry(night)).toEqual(geometry(day));
  else expect(geometry(night)).not.toEqual(geometry(day));
});
