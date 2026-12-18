import { renderToStaticMarkup } from "react-dom/server";
import { expect, it } from "vitest";
import { WeatherIcon } from "./WeatherIcon";
import { condition } from "./weather";

const codes = [
  0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 71, 73, 75, 77,
  80, 81, 82, 85, 86, 95, 96, 99,
];

it.each(codes)("mostra un'icona Aria per il codice %i", (code) => {
  for (const day of [0, 1]) {
    const markup = renderToStaticMarkup(
      <WeatherIcon code={code} day={day} size={42} />,
    );
    expect(markup).toContain(`aria-label="${condition(code)}"`);
    expect(markup).toContain("/assets/meteo/");
    expect(markup).toContain('width="42"');
  }
});

it.each([
  [51, 0, "drizzle-night"],
  [86, 0, "snow-showers-night"],
  [61, 0, "rain-night"],
  [61, 1, "rain"],
  [71, 0, "snow"],
  [85, 1, "snow-showers"],
  [95, 0, "storm-night"],
] as const)("codice %i con is_day=%i usa %s", (code, day, icon) => {
  const markup = renderToStaticMarkup(<WeatherIcon code={code} day={day} />);
  expect(markup).toContain(`/assets/meteo/${icon}.svg`);
});
