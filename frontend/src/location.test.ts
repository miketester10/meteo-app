import { afterEach, expect, it, vi } from "vitest";
import { loadLastCity, saveLastCity, locate } from "./location";
import { rome } from "./weather";

afterEach(() => {
  vi.unstubAllGlobals();
});

it("ripristina una città scelta esplicitamente", () => {
  const values = new Map<string, string>();
  vi.stubGlobal("localStorage", {
    setItem: (key: string, value: string) => values.set(key, value),
    getItem: (key: string) => values.get(key),
  });
  expect(loadLastCity()).toBeNull();
  saveLastCity(rome);
  expect(loadLastCity()).toEqual(rome);
});

it("ignora coordinate non valide", () => {
  vi.stubGlobal("localStorage", {
    getItem: () => JSON.stringify({ ...rome, latitude: 91 }),
  });
  expect(loadLastCity()).toBeNull();
});

it("ignora dati illeggibili", () => {
  vi.stubGlobal("localStorage", { getItem: () => "{" });
  expect(loadLastCity()).toBeNull();
});

it("evita di richiedere la posizione su HTTP in rete locale", async () => {
  vi.stubGlobal("window", { isSecureContext: false });
  await expect(locate()).rejects.toThrow("Posizione non disponibile");
});
