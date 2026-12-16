import { describe, expect, it } from "vitest";
import { condition, dateLabel, degrees } from "./weather";

describe("Previsioni", () => {
  it("mostra anche lo zero e converte prima di arrotondare", () => {
    expect(degrees(0, "°C")).toBe("0°");
    expect(degrees(-1.4, "°F")).toBe("29°");
  });

  it("mantiene la data locale anche a mezzanotte", () => {
    expect(dateLabel("2025-01-01T00:00")).toBe("Mercoledì 1 gennaio");
  });

  it.each([
    [0, "Sereno"],
    [45, "Nebbia"],
    [85, "Neve"],
    [95, "Temporale"],
  ] as const)("interpreta il codice %i", (code, label) => {
    expect(condition(code)).toBe(label);
  });
});
