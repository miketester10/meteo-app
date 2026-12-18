import { lazy, Suspense, useEffect, useState } from "react";
import {
  ActionIcon,
  Button,
  Menu,
  Loader,
  useMantineColorScheme,
  SegmentedControl,
} from "@mantine/core";
import { Star, MapPin, CloudSun, ChevronDown, Sun, Moon } from "lucide-react";
import { loadLastCity, saveLastCity, locate } from "./location";
import {
  cities,
  errorMessage,
  forecast,
  getData,
  rome,
  type City,
  type Weather,
} from "./weather";
import { CitySearch } from "./Search";

const Dashboard = lazy(() =>
  import("./Dashboard").then((module) => ({ default: module.Dashboard })),
);

function loadFavorites(): City[] {
  try {
    return cities.parse(
      JSON.parse(localStorage.getItem("aria-favorites") ?? "[]"),
    );
  } catch {
    return [];
  }
}

function ThemeSwitch() {
  const { colorScheme, setColorScheme } = useMantineColorScheme();
  const dark = colorScheme === "dark";
  const label = dark ? "Attiva tema chiaro" : "Attiva tema scuro";

  return (
    <ActionIcon
      className="theme"
      radius="xl"
      size={38}
      variant="subtle"
      title={label}
      aria-label={label}
      onClick={() => setColorScheme(dark ? "light" : "dark")}
    >
      {dark ? <Sun size={21} /> : <Moon size={21} />}
    </ActionIcon>
  );
}

export function App() {
  const [city, setCity] = useState(loadLastCity);
  const [favorites, setFavorites] = useState(loadFavorites);
  const [unit, setUnit] = useState("°C");
  const [data, setData] = useState<Weather>();
  const [error, setError] = useState<string>();
  const [reload, setReload] = useState(0);
  const saved = favorites.some((item) => item.id === city?.id);

  function selectCity(selected: City) {
    saveLastCity(selected);
    setCity(selected);
  }

  useEffect(() => {
    if (city) return;

    // Se l'utente seleziona una città mentre attende il GPS, prevale la scelta manuale.
    let active = true;
    locate()
      .then((position) => {
        if (active) setCity(position);
      })
      .catch(() => {
        if (active) setCity(rome);
      });

    return () => {
      active = false;
    };
  }, [city]);

  function toggleFavorite() {
    if (!city) return;

    const updated = saved
      ? favorites.filter((item) => item.id !== city.id)
      : [...favorites, city];

    setFavorites(updated);

    try {
      localStorage.setItem("aria-favorites", JSON.stringify(updated));
    } catch {
      window.alert(
        "Salvataggio non disponibile. I preferiti resteranno in memoria solo in questa pagina.",
      );
    }
  }

  useEffect(() => {
    if (!city) return;

    const controller = new AbortController();
    setData(undefined);
    setError(undefined);

    getData(
      "forecast?latitude=" + city.latitude + "&longitude=" + city.longitude,
      forecast,
      controller.signal,
    )
      .then(setData)
      .catch((cause: unknown) => {
        if (!controller.signal.aborted) {
          setError(
            errorMessage(
              cause,
              "Previsioni non disponibili per " + city.name + ".",
            ),
          );
        }
      });

    const timer = setTimeout(() => setReload((value) => value + 1), 900000);

    return () => {
      controller.abort();
      clearTimeout(timer);
    };
  }, [city, reload]);

  return (
    <>
      <header>
        <nav>
          <div className="brand">
            <CloudSun size={38} strokeWidth={2.2} />
            Aria
          </div>

          <CitySearch select={selectCity} />

          <Menu position="bottom-end" radius="md" shadow="sm" width={240}>
            <Menu.Target>
              <Button
                className="favorites"
                variant="subtle"
                color="dark"
                aria-label="Preferiti"
                leftSection={<Star size={19} />}
                rightSection={<ChevronDown size={16} />}
              >
                Preferiti
              </Button>
            </Menu.Target>
            <Menu.Dropdown>
              {favorites.length === 0 && (
                <Menu.Label>
                  Usa la stella accanto alla città per aggiungerla ai preferiti.
                </Menu.Label>
              )}
              {favorites.map((item) => (
                <Menu.Item
                  key={item.id}
                  leftSection={<MapPin size={16} />}
                  onClick={() => selectCity(item)}
                >
                  {[item.name, item.country].filter(Boolean).join(", ")}
                </Menu.Item>
              ))}
            </Menu.Dropdown>
          </Menu>

          <ThemeSwitch />
          <SegmentedControl
            radius="xl"
            data={["°C", "°F"]}
            value={unit}
            onChange={setUnit}
            color="blue"
          />
        </nav>
      </header>

      <main>
        {!city ? (
          <div className="message" role="status">
            <Loader />
            Ricerca della posizione…
            <Button variant="light" onClick={() => setCity(rome)}>
              Continua con Roma
            </Button>
          </div>
        ) : error ? (
          <div className="message" role="alert">
            {error}
            <Button onClick={() => setReload(reload + 1)}>Riprova</Button>
          </div>
        ) : data ? (
          <Suspense fallback={<Loader />}>
            <Dashboard
              city={city}
              data={data}
              unit={unit}
              favorite={
                city.id !== 0 && (
                  <ActionIcon
                    aria-label={
                      saved ? "Rimuovi dai preferiti" : "Aggiungi ai preferiti"
                    }
                    aria-pressed={saved}
                    onClick={toggleFavorite}
                    radius="xl"
                    variant="transparent"
                    color="dark"
                  >
                    <Star size={22} fill={saved ? "#ffbf35" : "none"} />
                  </ActionIcon>
                )
              }
            />
          </Suspense>
        ) : (
          <div className="message">
            <Loader />
            Caricamento meteo per {city.name}…
          </div>
        )}

        <footer>
          Dati meteo di <a href="https://open-meteo.com/">Open-Meteo</a> ·
          Località di <a href="https://www.geonames.org/">GeoNames</a>
        </footer>
      </main>
    </>
  );
}
