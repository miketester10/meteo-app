# Aria · Previsioni meteo

Aria è un’app meteo in italiano per desktop e dispositivi mobili. Cerca una città o usa la posizione del dispositivo per consultare le condizioni attuali, le prossime 24 ore e le previsioni a sette giorni.

![Aria in modalità scura con le previsioni di Roma, le temperature orarie e gli orari di alba e tramonto](docs/aria.png)

## Avvio rapido

Per avviare l’intera applicazione dal codice sorgente servono Git, JDK 21, Maven, Node.js e npm. La build è stata verificata con Maven 3.9.9, Node.js 24 e npm 11. Serve una connessione Internet per scaricare le dipendenze e consultare il meteo. Non occorrono database o chiavi API.

Esegui questi comandi in una cartella di lavoro vuota, su Linux o Windows.

```sh
git clone https://github.com/miketester10/meteo-app.git
cd meteo-app/frontend
npm ci
npm run build
cd ../backend
mvn clean package
java -jar target/meteo-1.0.0.jar
```

Apri [Aria](http://localhost:8080) o [Swagger UI](http://localhost:8080/swagger-ui/index.html). Maven include nel JAR il contenuto di `frontend/dist`, quindi l’ordine delle due build è importante. Se hai già il JAR basta Java 21.

## Deploy con Docker su Oracle Cloud

Per il deploy servono Git, Docker Engine, Docker Compose v2 e una connessione Internet. Non occorre installare Java, Maven, Node.js o npm sul server: la build multi-stage li usa soltanto negli ambienti di compilazione.

Il [Dockerfile](Dockerfile) esegue tre passaggi:

1. Node.js 24 installa le dipendenze con `npm ci`, esegue Vitest e compila React.
2. Maven con JDK 21 copia `frontend/dist` nel percorso previsto dal POM ed esegue `mvn clean package` (compilazione Java, test e creazione del JAR).
3. Java 21 JRE esegue il JAR in un solo container, senza gli strumenti di build e con un utente non root.

Il [docker-compose.yml](docker-compose.yml) usa la rete Docker esterna esistente `proxy-manager`. La porta 8080 viene dichiarata con `expose`, non con `ports`: non viene pubblicata sull'host. I container della stessa rete possono comunque raggiungerla. Non occorre aprire la porta 8080 nel firewall o nelle regole di ingresso Oracle Cloud.

### Avvio

Verifica che Nginx Proxy Manager sia collegato alla rete:

```sh
docker network inspect proxy-manager
```

Se la rete non esiste, creala con `docker network create proxy-manager` e collega anche Nginx Proxy Manager tramite la configurazione del suo Compose. Poi, sul server:

```sh
git clone https://github.com/miketester10/meteo-app.git
cd meteo-app
docker compose config --quiet
docker compose up -d --build
docker compose ps
docker compose logs -f
```

### Aggiornamento e verifica

```sh
git pull
docker compose up -d --build
docker compose ps
docker compose logs --tail=100
```

Apri il dominio per verificare la pagina iniziale, `/swagger-ui/index.html` per Swagger e `/api/cities?name=Roma` per controllare una chiamata al provider meteo. Controlla con `docker compose ps` che non sia presente una mappatura pubblicata per 8080. Per arrestare l'app usa `docker compose down`: la rete esterna resta disponibile per gli altri container.

Docker esegue i test quando ricostruisce le fasi di compilazione. Per rieseguire tutti i test anche se Docker ha già in cache le immagini intermedie, usa `docker compose build --no-cache`. Per verificare i singoli moduli consulta [Test e verifiche](#test-e-verifiche).

## Funzionalità

- **Meteo attuale** con temperatura reale e percepita, umidità, vento, pressione e indice UV massimo.
- **Previsioni orarie** con probabilità di precipitazioni. Scorri con il dito o usa le frecce.
- **Riepilogo settimanale** con temperature minime e massime e probabilità di precipitazioni. La scheda del sole mostra alba, tramonto e durata del giorno per oggi.
- **Preferiti e personalizzazione** con città salvate nel browser, selettore °C/°F e temi chiaro e scuro.

### Città iniziale e privacy

Aria ripristina l’ultima città scelta nella ricerca o dai preferiti. Se manca, chiede al browser la posizione. Se il permesso viene negato, la posizione è indisponibile o trascorrono 15 secondi, mostra Roma. Puoi anche scegliere subito «Continua con Roma».

La posizione appare come «La mia posizione». Le coordinate arrotondate a due decimali passano dal backend a Open-Meteo per ottenere il meteo. Aria non le salva nel localStorage. Solo la selezione esplicita di una città aggiorna la voce `aria-last-city`.

Il tema iniziale è Midnight Atmosphere. Il pulsante sole/luna cambia tema. Il browser ricorda tema e città separatamente per ogni indirizzo e porta.

Per provare il GPS usa `localhost` sul PC oppure HTTPS con un certificato attendibile sul telefono. Tramite HTTP sull’IP della rete locale funzionano ricerca, preferiti e previsioni, ma senza GPS.

## Architettura

| Percorso | Responsabilità |
| --- | --- |
| [frontend/src](frontend/src) | React, TypeScript, Mantine e Lucide React. Zod verifica le risposte HTTP. |
| [backend/src/main/java/it/aria/meteo](backend/src/main/java/it/aria/meteo) | Spring Boot 4, validazione dei DTO, chiamate a Open-Meteo e gestione degli errori. |
| [backend/src/test](backend/src/test) | Test di controller, servizio meteo, pagine di errore, codifica UTF-8 e contratto OpenAPI. |

Il browser interroga soltanto le API relative a `/api`. Spring Boot inoltra le richieste al provider e restituisce i campi usati dalla dashboard. Le previsioni vengono aggiornate ogni 15 minuti e gli orari seguono il fuso della città.

### Come il frontend verifica le risposte

Prima di visualizzare i dati, [weather.ts](frontend/src/weather.ts) usa Zod per controllare date e orari ISO locali, percentuali tra 0 e 100, codici meteo interi tra 0 e 99 e valori di `is_day` pari a 0 o 1. Le serie orarie e giornaliere devono avere la stessa lunghezza del rispettivo array `time`. La dashboard richiede almeno 24 fasce dall’ora corrente inclusa e sette giorni. Alba, tramonto, probabilità di precipitazioni e indice UV possono contenere valori nulli.

Se una risposta 200 è incompleta, Aria mostra un avviso. Per gli errori HTTP il frontend verifica il formato `ProblemDetail` e la corrispondenza tra `status` e il codice HTTP. Mostra i messaggi di `errors` quando presenti, altrimenti usa `detail`. Se riceve HTML o un errore non riconosciuto, mostra un messaggio generico. Per le previsioni puoi premere **Riprova**.

### Cache in memoria

Il backend tiene in RAM, con Caffeine, le risposte di Open-Meteo: previsioni per cella di circa un chilometro (coordinate arrotondate a due decimali) per 10 minuti e ricerche città normalizzate per 24 ore. Utenti vicini condividono la stessa risposta senza chiamare di nuovo il provider. La cache vive nel processo e si svuota al riavvio: con una sola istanza non serve Redis. Gli errori del provider non vengono cachati.

## Sviluppo locale

Per lavorare con il ricaricamento automatico del frontend apri due terminali nella radice del progetto. Arresta prima l’eventuale JAR in esecuzione sulla porta 8080.

### Backend

```sh
cd backend
mvn spring-boot:run
```

Spring Boot espone le API sulla porta 8080. Puoi verificare la connessione aprendo la [ricerca di Roma](http://localhost:8080/api/cities?name=Roma).

### Frontend

```sh
cd frontend
npm ci
npm run dev
```

Apri [localhost:5173](http://localhost:5173). Vite inoltra le richieste a `/api` al backend locale.

## Swagger UI e contratto OpenAPI

Con il backend avviato apri [Swagger UI](http://localhost:8080/swagger-ui/index.html). Puoi scaricare la specifica in [JSON](http://localhost:8080/v3/api-docs) o [YAML](http://localhost:8080/v3/api-docs.yaml).

Espandi una richiesta, seleziona **Try it out**, compila i campi e premi **Execute**. Entrambe le GET ricevono parametri nella query, senza corpo JSON. I DTO di ingresso annotati con `@ParameterObject` sono visualizzati come singoli parametri della query; in **Schemas** trovi i modelli delle risposte con i tipi dei campi.

| Endpoint | DTO di ingresso | Risposta 200 |
| --- | --- | --- |
| GET `/api/cities` | `CitySearchRequest` con `name` obbligatorio | Lista di `City` |
| GET `/api/forecast` | `ForecastRequest` con `latitude` e `longitude` obbligatorie | `Forecast` con `Current`, `Hourly` e `Daily` |

**Errori di validazione** — Ogni campo di `errors` contiene un array anche per una sola violazione. Con `/api/forecast?latitude=-10&longitude=-200` si ottiene `{"longitude":["La longitudine minima è -180"]}` dentro `errors`. Con `/api/cities?name=` la lista `errors.name` contiene sia il messaggio sul nome obbligatorio sia quello sulla lunghezza. Per lo stesso campo gli errori di presenza (`@NotBlank`/`@NotNull`) compaiono sempre per primi. Consulta la [guida agli errori](docs/gestione-errori.md) per gli esempi completi.

I parametri mancanti, non numerici o fuori limite restituiscono 400 in `application/problem+json`. Spring e Swagger usano entrambi [ValidationProblemDetail](backend/src/main/java/it/aria/meteo/dto/ValidationProblemDetail.java) per le risposte 400. La classe estende `ProblemDetail` e aggiunge `errors` come mappa di array di stringhe. Aria omette il campo opzionale `type`, che ha valore implicito `about:blank`. Gli errori 429, 502 e 503 usano `ProblemDetail` con tipo `application/problem+json`. La [configurazione OpenAPI](backend/src/main/java/it/aria/meteo/config/OpenApiConfig.java) esclude la mappa interna `properties` da entrambi gli schemi di errore. In Swagger UI espandi **Responses** per vedere le risposte documentate di ciascuna operazione. Il test `OpenApiTest` controlla la specifica generata senza contattare il servizio meteo.

### Esempi e verifica

- [GET /api/cities?name=Roma](http://localhost:8080/api/cities?name=Roma) restituisce fino a sei risultati. Il nome deve contenere da 2 a 80 caratteri dopo la rimozione degli spazi iniziali e finali. Nessun risultato produce una lista vuota.
- [GET /api/forecast?latitude=41.89193&longitude=12.51133](http://localhost:8080/api/forecast?latitude=41.89193&longitude=12.51133) restituisce `current`, `hourly` e `daily`. Le temperature sono in °C, il vento in km/h e la pressione in hPa.

## Gestione centralizzata delle eccezioni

Per le coordinate, [ForecastRequest](backend/src/main/java/it/aria/meteo/dto/ForecastRequest.java) distingue due fasi. Entrambe possono produrre **400 Bad Request** prima della chiamata a Open-Meteo.

1. Spring associa i parametri a due stringhe. Se una coordinata manca, è vuota o contiene solo spazi, `@NotBlank` blocca la richiesta prima che il controller esegua il metodo. In questa fase vengono segnalati soltanto gli errori di presenza.
2. Quando entrambe le stringhe superano il primo controllo, il controller chiama `request.coordinates()`. Il metodo raccoglie gli errori di formato e intervallo di entrambe le coordinate in una sola `InvalidCoordinateException`.

[ValidationErrors](backend/src/main/java/it/aria/meteo/exception/ValidationErrors.java) restituisce lo stesso formato JSON in entrambi i casi. La [guida agli errori](docs/gestione-errori.md#3-parametri-sbagliati-su-un-endpoint-esistente) mostra cosa cambia quando si combinano errori diversi.

Se fallisce la chiamata esterna, [WeatherService](backend/src/main/java/it/aria/meteo/service/WeatherService.java) lascia propagare l’eccezione. Spring la gestisce tramite [ProviderErrors](backend/src/main/java/it/aria/meteo/exception/ProviderErrors.java).

L’annotazione `@RestControllerAdvice` rende i gestori disponibili a entrambi gli endpoint. Ogni metodo annotato con `@ExceptionHandler` indica quale eccezione sa gestire. In questo modo la ricerca e le previsioni applicano le stesse regole senza duplicare blocchi `try-catch`.

| Caso | Eccezione | Metodo di `ProviderErrors` | Risposta |
| --- | --- | --- | --- |
| Timeout o connessione rifiutata | `ResourceAccessException` | `unreachable()` | 503 Service Unavailable |
| Open-Meteo risponde 429 | `RestClientResponseException` con status 429 | `providerHttpError()` | 429 Too Many Requests |
| Open-Meteo risponde con un altro 4xx/5xx | `RestClientResponseException` | `providerHttpError()` | 502 Bad Gateway |
| Corpo assente o illeggibile, previsioni incomplete oppure città Geocoding incomplete | `RestClientException` senza status HTTP | `invalidResponse()` | 502 Bad Gateway |

Per gli errori 429, 502 e 503, `/api/cities` e `/api/forecast` restituiscono lo stesso `detail` a parità di stato HTTP. Il messaggio originale dell’eccezione resta nei log del backend con l’intero stack trace.

**Perché un 429 del provider arriva al client?** `RestClientResponseException` è una sottoclasse di `RestClientException`: Spring sceglie l’handler più specifico tra quelli di `ProviderErrors`. Il 429 di Open-Meteo è il limite di richieste del provider meteo, non un limite interno di Aria; il client deve riprovare più tardi.

Le risposte del provider vengono validate con le annotazioni Jakarta Bean Validation dichiarate su `Forecast` e `City` prima di essere restituite o cachate. Per la ricerca città, un corpo JSON valido senza `results`, oppure con `results: []`, indica che non ci sono corrispondenze: Aria restituisce **200** con `[]`. Una città presente ma incompleta, per esempio `results: [{}]`, produce invece **502**. Se manca l’intero corpo della risposta del provider, restituisce **502**.

**Perché un timeout produce 503 anche se `ResourceAccessException` estende `RestClientException`?** Spring sceglie il gestore più specifico tra quelli di `ProviderErrors`. Per un timeout di connessione, quindi, chiama `unreachable()`.

Una GET a un endpoint inesistente sotto `/api` restituisce **404** in `application/problem+json`, anche dal browser. Per verificarlo esegui `curl -i -H "Accept: text/html" http://localhost:8080/api/inesistente`. Il percorso richiesto compare in `instance`.

### Esempi di risposta

I metodi di `ProviderErrors` usano `ProblemDetail.forStatusAndDetail(...)` per impostare il codice HTTP e il messaggio. Spring serializza l’errore come `application/problem+json`. Il campo `detail` spiega il problema e `instance` identifica il percorso richiesto.

**503 — Timeout durante la richiesta delle previsioni**

```json
{
  "title": "Service Unavailable",
  "status": 503,
  "detail": "Servizio esterno irraggiungibile",
  "instance": "/api/forecast"
}
```

**429 — Limite di richieste del provider durante la ricerca di una città**

```json
{
  "title": "Too Many Requests",
  "status": 429,
  "detail": "Troppe richieste al servizio meteo, riprova più tardi",
  "instance": "/api/cities"
}
```

**502 — Risposta non valida durante la ricerca di una città**

```json
{
  "title": "Bad Gateway",
  "status": 502,
  "detail": "Risposta del servizio esterno non valida",
  "instance": "/api/cities"
}
```

Per riprodurre i casi senza contattare Open-Meteo, esegui `mvn -Dtest=WeatherControllerTest test` da `backend/`. Mockito simula le eccezioni del servizio e MockMvc verifica il codice HTTP e i campi `status` e `detail` del JSON.

## Test e verifiche

| Cartella | Comando | Verifica |
| --- | --- | --- |
| `frontend/` | `npm test` | Vitest controlla date, temperature, codici meteo, icone, posizione, [schemi Zod ed errori HTTP](frontend/src/weatherApi.test.ts). |
| `frontend/` | `npm run build` | TypeScript controlla i tipi e Vite genera i file statici. |
| `backend/` | `mvn test` | JUnit verifica le API e gli errori. MockMvc e Mockito simulano i guasti, MockRestServiceServer controlla le richieste a Open-Meteo e OpenApiTest verifica Swagger. |
| `backend/` | `mvn clean package` | Esegue i test e crea il JAR in `target/`. |

### Icone meteo Aria

[WeatherIcon](frontend/src/WeatherIcon.tsx) sceglie un SVG statico in base alla condizione e a `is_day`. Per le previsioni giornaliere usa la variante diurna. I codici 85 e 86 mostrano una nuvola con fiocchi, gli altri codici neve un fiocco singolo. Il file `sleet.svg` è riservato alla pioggia mista a neve, che i codici attualmente gestiti non identificano esplicitamente.

Per verificare le icone esegui `npm test` e `npm run build` da `frontend/`. Con l’app avviata controlla il contrasto nei temi chiaro e scuro nella scheda attuale e nelle previsioni orarie e giornaliere.

## Risoluzione dei problemi

Per le richieste HTML gestite da `/error`, Spring Boot usa `static/error/4xx.html` per gli errori del client e `static/error/5xx.html` per quelli del server. Gli handler delle API mantengono le risposte JSON dettagliate. Per provare entrambe le pagine senza causare guasti sul server, esegui `mvn -Dtest=ErrorPageTest test` da `backend/`.

- **Swagger genera URL HTTP dietro un reverse proxy HTTPS** — `server.forward-headers-strategy=framework` in `application.properties` consente di usare il protocollo originale indicato da `X-Forwarded-Proto`. Il proxy deve sovrascrivere gli header inoltrati ricevuti dal client.
- **Porta 8080 occupata** — Avvia il JAR con `java -jar target/meteo-1.0.0.jar --server.port=8090` e apri [localhost:8090](http://localhost:8090).
- **API raggiungibili ma pagina iniziale assente** — Controlla che esista `frontend/dist/index.html`, poi ricrea il JAR con `mvn clean package` da `backend/`.
- **Prova sul telefono** — Su una rete Wi-Fi fidata avvia il JAR con `--server.address=0.0.0.0` e apri `http://<IP-del-PC>:8080`. Anche Swagger sarà raggiungibile sulla rete locale.

## Dati e risorse

Le previsioni provengono da [Open-Meteo](https://open-meteo.com/), le località da [GeoNames](https://www.geonames.org/). Le condizioni meteo usano il [set SVG Aria](frontend/src/assets/meteo). I controlli dell’interfaccia usano [Lucide React](https://lucide.dev/). Prima di distribuire l’app verifica le [condizioni di utilizzo di Open-Meteo](https://open-meteo.com/en/terms).

Per contribuire consulta [AGENTS.md](AGENTS.md).
