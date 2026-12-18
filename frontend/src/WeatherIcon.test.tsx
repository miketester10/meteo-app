import sprite from "./weather-icons.svg?raw";
import { renderToStaticMarkup } from "react-dom/server";
import { expect, it } from "vitest";
import { WeatherIcon } from "./WeatherIcon";
import { condition } from "./weather";

const codes = [
  0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 71, 73, 75, 77,
  80, 81, 82, 85, 86, 95, 96, 99,
];

it("mantiene statiche le forme condivise e risolve i riferimenti interni", () => {
  expect(sprite).not.toMatch(/<animate| opacity="0"/);
  for (const [, id] of sprite.matchAll(/href="#([^"]+)"/g)) {
    expect(sprite).toContain(`id="${id}"`);
  }
});

it.each(codes)("mostra un'icona statica per il codice %i", (code) => {
  for (const day of [0, 1]) {
    const svg = renderToStaticMarkup(
      <WeatherIcon code={code} day={day} size={42} />,
    );
    expect(svg).toContain(`aria-label="${condition(code)}"`);
    expect(svg).toContain("<svg");
    expect(svg).not.toMatch(/<animate| opacity="0"/);
    const id = svg.match(/weather-icons[^"]*#([^"]+)/)?.[1];
    if (id) {
      expect(sprite).toContain(`id="${id}"`);
      expect(id.endsWith("-night")).toBe(!day && id !== "snow");
    }
    if ([71, 73, 75, 77].includes(code)) expect(id).toBe("snow");
    if ([85, 86].includes(code))
      expect(id).toBe(day ? "snow-showers" : "snow-showers-night");
    if ([61, 63, 65, 80, 81, 82].includes(code))
      expect(id).toBe(day ? "rain" : "rain-night");
  }
});
