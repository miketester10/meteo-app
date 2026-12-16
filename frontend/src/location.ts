import { cities, type City } from "./weather";

const lastCityKey = "aria-last-city";

export function loadLastCity(): City | null {
  try {
    return cities.element.parse(
      JSON.parse(localStorage.getItem(lastCityKey) ?? "null"),
    );
  } catch {
    // Una voce corrotta o lo spazio di archiviazione bloccato non devono fermare l'avvio.
    return null;
  }
}

export function saveLastCity(city: City) {
  try {
    localStorage.setItem(lastCityKey, JSON.stringify(city));
  } catch {
    // Se il browser blocca lo storage, la selezione resta valida in memoria.
  }
}

export function locate(): Promise<City> {
  return new Promise((resolve, reject) => {
    if (!window.isSecureContext || !navigator.geolocation) {
      reject(new Error("Posizione non disponibile"));
      return;
    }
    // Il timeout del browser può escludere l'attesa del consenso.
    const timer = window.setTimeout(
      () => reject(new Error("Tempo scaduto")),
      15000,
    );
    navigator.geolocation.getCurrentPosition(
      ({ coords }) => {
        clearTimeout(timer);

        // Al meteo basta una precisione di circa un chilometro.
        resolve({
          id: 0,
          name: "La mia posizione",
          latitude: Number(coords.latitude.toFixed(2)),
          longitude: Number(coords.longitude.toFixed(2)),
        });
      },
      (error) => {
        clearTimeout(timer);
        reject(error);
      },
      { timeout: 8000, maximumAge: 300000 },
    );
  });
}
