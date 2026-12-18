import { renderToStaticMarkup } from "react-dom/server";
import { expect, it } from "vitest";
import { WeatherIcon } from "./WeatherIcon";
import { condition } from "./weather";

const codes = [
  0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 71, 73, 75, 77,
  80, 81, 82, 85, 86, 95, 96, 99,
];

it.each(codes)("mostra un'icona Lucide per il codice %i", (code) => {
  for (const day of [0, 1]) {
    const svg = renderToStaticMarkup(
      <WeatherIcon code={code} day={day} size={42} />,
    );
    expect(svg).toContain(`aria-label="${condition(code)}"`);
    expect(svg).toContain("lucide-");
    expect(svg).not.toMatch(/<animate|<use | opacity="0"/);
  }
});

it.each([
  [61, 0, "cloud-moon-rain"],
  [61, 1, "cloud-rain"],
  [71, 0, "snowflake"],
  [85, 1, "cloud-snow"],
  [95, 0, "cloud-lightning"],
] as const)("codice %i con is_day=%i usa %s", (code, day, icon) => {
  const svg = renderToStaticMarkup(<WeatherIcon code={code} day={day} />);
  expect(svg).toContain(`lucide-${icon}`);
});
