import { useEffect, useState, type ReactNode } from "react";
import { useMergedRef, useResizeObserver } from "@mantine/hooks";
import { ActionIcon } from "@mantine/core";
import {
  ArrowDown,
  ArrowUp,
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  Clock3,
  Droplet,
  Droplets,
  Gauge,
  MapPin,
  Sun,
  Sunrise,
  Sunset,
  Wind,
} from "lucide-react";
import { Landscape } from "./Landscape";
import { WeatherIcon } from "./WeatherIcon";
import {
  condition,
  currentHourIndex,
  displayedHours,
  dateLabel,
  degrees,
  type City,
  type Weather,
} from "./weather";

type Props = { data: Weather; unit: string };

export function Dashboard({
  city,
  data,
  unit,
  favorite,
}: Props & { city: City; favorite: ReactNode }) {
  const { current, daily } = data;

  return (
    <>
      <section className="panel">
        <div className="hero">
          <Landscape day={!!current.is_day} />
          <div className="summary">
            <div className="place">
              <MapPin size={24} />
              <h1>
                {city.name}
                {city.country && <small>, {city.country}</small>}
              </h1>
              {favorite}
            </div>
            <div className="date">
              {dateLabel(current.time)} · {current.time.slice(11)} ora locale
            </div>
            <div className="temperature">
              <strong>{degrees(current.temperature_2m, unit)}</strong>
              <WeatherIcon
                code={current.weather_code}
                day={current.is_day}
                size={94}
              />
            </div>
            <div className="condition">{condition(current.weather_code)}</div>
            <div className="range">
              <ArrowUp />
              {degrees(daily.temperature_2m_max[0], unit)}
              <ArrowDown />
              {degrees(daily.temperature_2m_min[0], unit)}
              <span>
                Percepita {degrees(current.apparent_temperature, unit)}
              </span>
            </div>
          </div>
        </div>
        <Metrics data={data} />
      </section>
      <Hourly data={data} unit={unit} />
      <div className="lower">
        <Weekly data={data} unit={unit} />
        <Sunlight data={data} />
      </div>
    </>
  );
}

function Metrics({ data }: { data: Weather }) {
  const { current, daily } = data;
  const metrics = [
    {
      label: "Umidità",
      icon: Droplets,
      value: current.relative_humidity_2m + "%",
    },
    {
      label: "Vento",
      icon: Wind,
      value: Math.round(current.wind_speed_10m) + " km/h",
    },
    {
      label: "Pressione",
      icon: Gauge,
      value: Math.round(current.surface_pressure) + " hPa",
    },
    { label: "Indice UV max", icon: Sun, value: daily.uv_index_max[0] ?? "–" },
  ];

  return (
    <div className="metrics">
      {metrics.map(({ label, icon: Icon, value }) => (
        <div key={label}>
          <div className="bubble">
            <Icon size={23} />
          </div>
          <div>
            {label}
            <b>{value}</b>
          </div>
        </div>
      ))}
    </div>
  );
}

function Rain({ value }: { value: number | null }) {
  return (
    <span className="rain">
      <Droplet size={13} fill="currentColor" />
      {value === null ? "–" : value + "%"}
    </span>
  );
}

function Hourly({ data, unit }: Props) {
  const { current, hourly } = data;
  const start = currentHourIndex(hourly.time, current.time);
  const [observe, rect] = useResizeObserver<HTMLDivElement>();
  const [list, setList] = useState<HTMLDivElement | null>(null);
  const ref = useMergedRef(observe, setList);
  const [scrollLeft, setScrollLeft] = useState(0);
  const count = Math.max(3, Math.min(10, Math.floor(rect.width / 91)));

  // Leggiamo lo spostamento reale anche dopo una rotazione del telefono.
  useEffect(() => {
    setScrollLeft(list?.scrollLeft ?? 0);
  }, [list, rect.width]);

  function scrollPage(direction: number) {
    if (!list) return;
    list.scrollBy({ left: direction * list.clientWidth });
  }

  const atEnd = list && scrollLeft + list.clientWidth >= list.scrollWidth - 1;

  return (
    <section className="panel padded">
      <div className="heading">
        <h2>
          <Clock3 />
          Previsioni orarie
        </h2>
        <ActionIcon
          aria-label="Ore precedenti"
          disabled={scrollLeft <= 1}
          onClick={() => scrollPage(-1)}
          variant="default"
          radius="xl"
        >
          <ChevronLeft size={17} />
        </ActionIcon>
        <ActionIcon
          aria-label="Ore successive"
          disabled={!!atEnd}
          onClick={() => scrollPage(1)}
          variant="default"
          radius="xl"
        >
          <ChevronRight size={17} />
        </ActionIcon>
      </div>
      <div
        className="hours"
        ref={ref}
        tabIndex={0}
        role="group"
        aria-label={`Prossime ${displayedHours} ore`}
        onScroll={(event) => setScrollLeft(event.currentTarget.scrollLeft)}
        style={{ "--visible-hours": count } as React.CSSProperties}
      >
        {Array.from({ length: displayedHours }, (_, index) => {
          const i = start + index;
          const now = i === start;

          return (
            <div
              className={now ? "now" : ""}
              key={i}
              title={dateLabel(hourly.time[i])}
            >
              {now ? "Ora" : hourly.time[i].slice(11)}
              <WeatherIcon
                code={now ? current.weather_code : hourly.weather_code[i]}
                day={now ? current.is_day : hourly.is_day[i]}
              />
              <b>
                {degrees(
                  now ? current.temperature_2m : hourly.temperature_2m[i],
                  unit,
                )}
              </b>
              <Rain value={hourly.precipitation_probability[i]} />
            </div>
          );
        })}
      </div>
    </section>
  );
}

function Weekly({ data, unit }: Props) {
  const { daily } = data;
  const low = Math.min(...daily.temperature_2m_min);
  const range = Math.max(...daily.temperature_2m_max) - low || 1;

  return (
    <section className="panel padded">
      <h2>
        <CalendarDays />
        Prossimi 7 giorni
      </h2>
      {daily.time.map((day, i) => {
        const min = daily.temperature_2m_min[i];
        const max = daily.temperature_2m_max[i];

        return (
          <div className="row" key={day}>
            <strong>
              {i === 0 ? "Oggi" : dateLabel(day, true).split(" ")[0]}
            </strong>
            <WeatherIcon code={daily.weather_code[i]} size={42} />
            <Rain value={daily.precipitation_probability_max[i]} />
            <span>{degrees(min, unit)}</span>
            <div className="track">
              <div
                style={{
                  marginLeft: ((min - low) / range) * 100 + "%",
                  width: ((max - min) / range) * 100 + "%",
                }}
              />
            </div>
            <b>{degrees(max, unit)}</b>
          </div>
        );
      })}
    </section>
  );
}

function Sunlight({ data }: { data: Weather }) {
  const { daily, current } = data;
  const rise = daily.sunrise[0];
  const set = daily.sunset[0];
  const minutes = (time: string) =>
    Number(time.slice(11, 13)) * 60 + Number(time.slice(14, 16));
  const duration = rise && set ? minutes(set) - minutes(rise) : 0;
  const fraction =
    rise && duration ? (minutes(current.time) - minutes(rise)) / duration : 0;

  return (
    <section className="panel padded solar">
      <h2>
        <Sun />
        Alba e tramonto
      </h2>
      <div className="solar-visual">
        <svg viewBox="0 0 300 125" aria-hidden="true">
          <defs>
            <linearGradient id="warm" x2="0" y2="1">
              <stop stopColor="#ffe8ac" />
              <stop offset="1" stopColor="#fffaf0" />
            </linearGradient>
          </defs>
          <path
            d="M15 115 Q150 -95 285 115"
            fill="url(#warm)"
            stroke="#ffb332"
            strokeWidth="2"
            strokeDasharray="5 5"
          />
          <path d="M0 115H300" stroke="#fdc563" />
          {fraction >= 0 && fraction <= 1 && (
            <circle
              cx={15 + 270 * fraction}
              cy={115 - 420 * fraction * (1 - fraction)}
              r="10"
              fill="#ffb332"
            />
          )}
        </svg>
        <div className="times">
          <div>
            <Sunrise />
            Alba<b>{rise?.slice(11) ?? "–"}</b>
          </div>
          <div>
            <Sunset />
            Tramonto<b>{set?.slice(11) ?? "–"}</b>
          </div>
        </div>
      </div>
      {duration > 0 && (
        <p>
          Ore di luce{" "}
          <b>
            {Math.floor(duration / 60)} h {duration % 60} min
          </b>
        </p>
      )}
    </section>
  );
}
