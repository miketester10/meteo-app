import { useEffect, useState } from "react";
import { Combobox, TextInput, useCombobox, Loader } from "@mantine/core";
import { Search, MapPin } from "lucide-react";
import { cities, errorMessage, getData, type City } from "./weather";

export function CitySearch({ select }: { select: (city: City) => void }) {
  const box = useCombobox({ onDropdownClose: () => box.resetSelectedOption() });
  const [query, setQuery] = useState("");
  const [results, setResults] = useState<City[]>([]);
  const [status, setStatus] = useState("");

  useEffect(() => {
    const name = query.trim();
    if (name.length < 2) return;

    // Annulliamo la ricerca precedente per evitare risultati in ritardo durante la digitazione.
    const controller = new AbortController();
    const timer = setTimeout(() => {
      getData(
        "cities?name=" + encodeURIComponent(name),
        cities,
        controller.signal,
      )
        .then((data) => {
          setResults(data);
          setStatus(data.length ? "" : "Nessuna città trovata");
        })
        .catch((cause: unknown) => {
          if (!controller.signal.aborted) {
            setStatus(errorMessage(cause, "Ricerca non disponibile"));
          }
        });
    }, 300);

    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [query]);

  return (
    <Combobox
      store={box}
      onOptionSubmit={(id) => {
        const city = results.find((item) => String(item.id) === id);
        if (city) select(city);
        setQuery("");
        box.closeDropdown();
      }}
    >
      <Combobox.Target>
        <TextInput
          className="search"
          aria-label="Cerca città"
          maxLength={80}
          placeholder="Cerca una città..."
          leftSection={<Search size={19} />}
          radius="xl"
          size="md"
          value={query}
          onChange={(event) => {
            setQuery(event.target.value);
            setResults([]);
            setStatus("Ricerca…");
            box.resetSelectedOption();
            box.openDropdown();
          }}
          onFocus={() => box.openDropdown()}
          onBlur={() => box.closeDropdown()}
        />
      </Combobox.Target>
      <Combobox.Dropdown hidden={query.trim().length < 2}>
        <Combobox.Options>
          {status && (
            <Combobox.Empty>
              {status === "Ricerca…" ? <Loader size="xs" /> : status}
            </Combobox.Empty>
          )}
          {results.map((city) => (
            <Combobox.Option key={city.id} value={String(city.id)}>
              <MapPin size={14} />{" "}
              {[city.name, city.admin1, city.country]
                .filter(Boolean)
                .join(", ")}
            </Combobox.Option>
          ))}
        </Combobox.Options>
      </Combobox.Dropdown>
    </Combobox>
  );
}
