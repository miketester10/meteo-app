import { renderToStaticMarkup } from "react-dom/server";
import { expect, it } from "vitest";
import { WeatherIcon } from "./WeatherIcon";

it.each([51, 61, 80, 71, 73, 75, 77, 85, 86])(
  "mostra le precipitazioni e aggiunge la luna solo di notte per il codice %i",
  (code) => {
    const day = renderToStaticMarkup(<WeatherIcon code={code} />);
    const night = renderToStaticMarkup(<WeatherIcon code={code} day={0} />);
    const snow = [71, 73, 75, 77, 85, 86].includes(code);
    for (const svg of [day, night]) {
      expect(svg).toContain(snow ? "#38bdf8" : "#159fe8");
      expect(svg).not.toContain('opacity="0"');
    }
    expect(day).not.toContain("#ffe59a");
    expect(night).toContain("#ffe59a");
  },
);
