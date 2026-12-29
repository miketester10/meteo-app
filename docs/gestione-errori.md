# Aria · Come Spring Boot gestisce gli errori

Apri [`/pippo`](https://ariameteo.it/pippo) e [`/api/pippo`](https://ariameteo.it/api/pippo) in due schede. Entrambe le richieste restituiscono **404**. La prima mostra una pagina di Aria, la seconda un documento JSON che spiega quale endpoint manca. La differenza nasce nel metodo `MissingApiEndpoint.notFound()`.

La guida segue le GET gestite da Spring Boot. Per provare gli esempi con il codice locale avvia il backend e sostituisci `https://ariameteo.it` con `http://localhost:8080`. I link pubblici dipendono dalla versione installata sul server.

## 1. Cosa guardare in una risposta HTTP

| Elemento | Chi lo invia | Cosa indica |
|---|---|---|
| `Accept: text/html` | Client | Il client preferisce una pagina HTML. |
| `Accept: application/json` | Client | Il client chiede JSON. |
| `Accept: */*` | Client | È accettabile qualsiasi formato. |
| `404 Not Found` | Server | Esito della richiesta. Lo stesso stato può accompagnare HTML o JSON. |
| `Content-Type: application/problem+json` | Server | Il corpo è un problema descritto in JSON secondo RFC 9457. |
| `Content-Type: text/html` | Server | Il corpo è una pagina HTML. |

Il browser invia normalmente una preferenza per HTML durante la navigazione. Postman permette di scegliere `Accept`. Anche il browser può mostrare JSON e Postman può ricevere HTML. Per capire cosa è arrivato controlla **lo status e il Content-Type della risposta**.

## 2. Due percorsi inesistenti, due risultati

```mermaid
flowchart TD
    A["GET a un percorso inesistente"] --> B["Nessun metodo del controller corrisponde"]
    B --> C["Anche la ricerca della risorsa statica fallisce"]
    C --> D["MissingApiEndpoint.notFound()"]
    D --> E{"Percorso /api o /api/…?"}
    E -->|Sì| F["404 · ProblemDetail JSON"]
    E -->|No| G["throw ex"]
    G --> H["Spring gestisce il 404 tramite /error"]
    H --> I{"Formato richiesto"}
    I -->|HTML| J["404 · 4xx.html"]
    I -->|JSON| K["404 · JSON predefinito"]
```

Il prefisso `/api` è una scelta dell'applicazione. In [MissingApiEndpoint.java](../backend/src/main/java/it/aria/meteo/exception/MissingApiEndpoint.java) l'handler è globale perché per un endpoint inesistente Spring non ha individuato alcun metodo di `WeatherController`.

```java
@ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
public ProblemDetail notFound(Exception ex, HttpServletRequest request)
        throws Exception {
    String path = request.getServletPath();
    if (!path.equals("/api") && !path.startsWith("/api/")) {
        throw ex;
    }

    return ProblemDetail.forStatusAndDetail(
        HttpStatus.NOT_FOUND, "Endpoint API inesistente"
    );
}
```

Nel percorso ordinario di Aria il gestore delle risorse statiche cerca il file e può sollevare `NoResourceFoundException`. L'handler copre anche `NoHandlerFoundException`, che può verificarsi se Spring non trova alcun gestore.

| Valore di `path` | `equals("/api")` | `startsWith("/api/")` | Azione |
|---|---|---|---|
| `/pippo` | falso | falso | `throw ex` |
| `/api/pippo` | falso | vero | Restituisce `ProblemDetail` |
| `/api` | vero | falso | Restituisce `ProblemDetail` |
| `/apicoltura` | falso | falso | `throw ex` |

La barra finale nel secondo controllo evita di includere `/apicoltura`. Per `/pippo` entrambe le condizioni negate sono vere. Con `throw ex` il metodo rilancia l'eccezione originale e lascia proseguire la gestione standard. Lo status rimane 404. Il codice non esegue il `return` successivo.

### Cosa succede dopo `throw ex`

Quando il container inoltra l'errore a `/error`, il `BasicErrorController` di Spring Boot sceglie la rappresentazione in base alla richiesta. Per HTML, il `DefaultErrorViewResolver` cerca prima una pagina per il codice esatto e poi una per la famiglia. In Aria le pagine statiche sono due.

| Status | Prima ricerca | Pagina disponibile | Titolo |
|---|---|---|---|
| 400 | `400.html` | [4xx.html](../backend/src/main/resources/static/error/4xx.html) | Richiesta non valida |
| 404 | `404.html` | [4xx.html](../backend/src/main/resources/static/error/4xx.html) | Richiesta non valida |
| 500 | `500.html` | [5xx.html](../backend/src/main/resources/static/error/5xx.html) | Servizio temporaneamente non disponibile |

Per questo la pagina generica mostra `4xx` anche per un 404. Il codice numerico preciso resta nella risposta HTTP. Aprire direttamente `/error/4xx.html` richiede il file statico e può restituire 200. Per provare davvero il 404 usa `/pippo`.

Le pagine sostituiscono la Whitelabel Error Page nei casi HTML gestiti da questa convenzione. Se Nginx Proxy Manager produce un 502 perché il container è spento, la richiesta non raggiunge Spring e la pagina può essere quella del proxy.

## 3. Parametri sbagliati su un endpoint esistente

Per `GET /api/forecast`, Spring associa la query a [ForecastRequest](../backend/src/main/java/it/aria/meteo/dto/ForecastRequest.java). La presenza dei valori viene verificata prima di entrare nel metodo di [WeatherController](../backend/src/main/java/it/aria/meteo/controller/WeatherController.java). Il formato e gli intervalli vengono controllati quando il controller chiama `request.coordinates()`.

```mermaid
flowchart TD
    A["GET /api/forecast"] --> B["Spring associa latitude e longitude come stringhe"]
    B --> C{"Entrambe superano @NotBlank?"}
    C -->|No| D["MethodArgumentNotValidException"]
    D --> E["ValidationErrors · 400 JSON con errors"]
    C -->|Sì| F["Il controller chiama request.coordinates()"]
    F --> G{"Entrambi i numeri sono finiti e nei limiti?"}
    G -->|No| H["InvalidCoordinateException"]
    H --> E
    G -->|Sì| I["WeatherService.forecast()"]
    I -->|Successo| J["200 · dati meteo"]
    I -->|Errore di rete| K["ProviderErrors · 503 JSON"]
    I -->|HTTP 429 del provider| M["ProviderErrors · 429 JSON"]
    I -->|Altro errore HTTP o RestClientException| L["ProviderErrors · 502 JSON"]
```

### Fase 1 · Presenza dei parametri

- `@ModelAttribute` associa i valori della query ai campi `String` del record. Il testo rimane disponibile per il controllo del formato.
- `@Valid` attiva `@NotBlank` su entrambi i campi. Un valore assente, vuoto o composto solo da spazi impedisce l’esecuzione del metodo del controller.
- `@ParameterObject` espone i due parametri in Swagger.

### Fase 2 · Conversione e intervalli

Quando entrambi i campi sono presenti e non vuoti, `coordinates()` chiama `parseOrCollect()` per ciascuno.

1. `Double.parseDouble()` converte il testo e rifiuta valori come `ciao` e `1 2`.
2. `Double.isFinite()` esclude `NaN` e le infinità, che il parser accetta.
3. Il metodo `parse()` verifica gli estremi inclusi, da −90 a 90 per la latitudine e da −180 a 180 per la longitudine.

Se un controllo fallisce, `parseOrCollect()` registra il messaggio e permette di verificare anche l’altro campo. Al termine, `coordinates()` lancia una sola [InvalidCoordinateException](../backend/src/main/java/it/aria/meteo/exception/InvalidCoordinateException.java) se ci sono errori. Altrimenti restituisce un record `Coordinates` con i due valori `double`.

[ValidationErrors.java](../backend/src/main/java/it/aria/meteo/exception/ValidationErrors.java) usa `@RestControllerAdvice(assignableTypes = WeatherController.class)`. Qui Spring conosce già il controller e può scegliere l'handler in base a quel tipo. Per `/api/pippo` manca proprio questa informazione.

### Come viene costruito il campo `errors`

```java
Map<String, List<String>> errors = new HashMap<>();
for (var error : ex.getBindingResult().getFieldErrors()) {
    String message = error.isBindingFailure()
        ? "Inserisci una coordinata numerica valida"
        : error.getDefaultMessage();

    errors.computeIfAbsent(error.getField(), field -> new ArrayList<>()).add(message);
}
```

Questo ciclo gestisce gli errori della prima fase. Per la seconda, `ValidationErrors.invalidCoordinate()` usa la mappa già raccolta nell’eccezione. In entrambi i casi ogni chiave identifica un campo e ogni valore è un array di messaggi.

In [CitySearchRequest](../backend/src/main/java/it/aria/meteo/dto/CitySearchRequest.java) un nome vuoto viola sia `@NotBlank` sia `@Size`. Alla prima violazione `computeIfAbsent` crea una lista per `name`. Alla seconda recupera la stessa lista. Ogni `add` conserva un messaggio, senza sovrascrivere il precedente. Per lo stesso campo gli errori di presenza (`@NotBlank`/`@NotNull`) compaiono sempre per primi.

**Migrazione dei client** — Ogni valore di `errors` passa da stringa ad array di stringhe, anche con una sola violazione. In TypeScript usa `Record<string, string[]>`. Per mostrare tutti i messaggi di un campo puoi usare `errors.name?.join(" · ")`. I campi validi sono assenti dalla mappa.

## 4. Come leggere i JSON

### Endpoint API inesistente

`GET /api/pippo` restituisce **404** con `Content-Type: application/problem+json`.

```json
{
  "detail": "Endpoint API inesistente",
  "instance": "/api/pippo",
  "status": 404,
  "title": "Not Found"
}
```

`status` è il codice HTTP, `title` il titolo generale, `detail` la spiegazione specifica e `instance` il percorso della richiesta. Nei risultati locali `instance` non include la query. Il campo opzionale `type` identifica la categoria del problema con un URI. Aria non chiama `setType()` e il JSON omette il campo. Secondo [RFC 9457, sezione 3.1.1](https://www.rfc-editor.org/rfc/rfc9457.html#section-3.1.1), in questo caso il client assume `about:blank`. Il frontend accetta `type` come facoltativo e usa `errors` e `detail` per i messaggi. L’header HTTP `Content-Type` indica invece il formato del corpo.

### Nome vuoto

`GET /api/cities?name=` restituisce **400**. L'array contiene entrambi i messaggi.

```json
{
  "detail": "Uno o più parametri non sono validi",
  "instance": "/api/cities",
  "status": 400,
  "title": "Bad Request",
  "errors": {
    "name": [
      "Il nome della città è obbligatorio",
      "Il nome deve contenere da 2 a 80 caratteri"
    ]
  }
}
```

Con `GET /api/cities` il parametro assente vale `null`. Solo `@NotBlank` fallisce e l'array contiene un messaggio.

### Coordinate vuote

`GET /api/forecast?latitude=&longitude=` restituisce **400** con `Content-Type: application/problem+json`.

```json
{
  "detail": "Uno o più parametri non sono validi",
  "instance": "/api/forecast",
  "status": 400,
  "title": "Bad Request",
  "errors": {
    "latitude": ["La latitudine è obbligatoria"],
    "longitude": ["La longitudine è obbligatoria"]
  }
}
```

Con `/api/forecast` senza parametri si ottengono gli stessi due errori. Negli esempi seguenti cambia la parte `errors` del problema.

| Richiesta GET | Campo | Unico messaggio nell'array |
|---|---|---|
| `/api/forecast?latitude=-10&longitude=-200` | `longitude` | La longitudine minima è -180 |
| `/api/forecast?latitude=ciao&longitude=12` | `latitude` | Inserisci una coordinata numerica valida |
| `/api/cities` | `name` | Il nome della città è obbligatorio |
| `/api/cities?name=x` | `name` | Il nome deve contenere da 2 a 80 caratteri |

Per `latitude=-10&longitude=-200`, la latitudine è compresa tra −90 e 90. Solo la longitudine è fuori dall'intervallo da −180 a 180.

### Due coordinate errate nella stessa richiesta

Con `GET /api/forecast?latitude=ciao&longitude=-200` entrambe le stringhe superano `@NotBlank`. Il controllo numerico segnala entrambi gli errori nella stessa risposta **400**.

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Uno o più parametri non sono validi",
  "instance": "/api/forecast",
  "errors": {
    "latitude": ["Inserisci una coordinata numerica valida"],
    "longitude": ["La longitudine minima è -180"]
  }
}
```

Con `GET /api/forecast?latitude=&longitude=-200` la prima fase segnala solo `errors.latitude`. La latitudine vuota blocca l’esecuzione di `coordinates()`, quindi il limite della longitudine non viene ancora verificato.

### Errore standard fuori dalle API

`GET /pippo` con `Accept: application/json` restituisce **404** con `Content-Type: application/json`. Il timestamp cambia a ogni richiesta.

```json
{
  "timestamp": "2026-12-17T20:01:39.357Z",
  "status": 404,
  "error": "Not Found",
  "path": "/pippo"
}
```

Questo corpo viene dalla gestione standard di Spring Boot. Se preferisci HTML, ripeti la stessa richiesta con `Accept: text/html`.

### Errori del servizio meteo

[ProviderErrors.java](../backend/src/main/java/it/aria/meteo/exception/ProviderErrors.java) registra l'eccezione nei log e restituisce un problema sintetico al client.

| Eccezione | Stato | `detail` per entrambi gli endpoint |
|---|---|---|
| `ResourceAccessException` | 503 Service Unavailable | Servizio esterno irraggiungibile |
| `RestClientResponseException` con status 429 | 429 Too Many Requests | Troppe richieste al servizio meteo, riprova più tardi |
| `RestClientResponseException` con altro status | 502 Bad Gateway | Risposta del servizio esterno non valida |
| Altra `RestClientException` gestita | 502 Bad Gateway | Risposta del servizio esterno non valida |

`RestClientResponseException` è una sottoclasse di `RestClientException`: Spring sceglie l'handler più specifico tra quelli di `ProviderErrors`. Il 429 di Open-Meteo è il limite di richieste del provider meteo, non un limite interno di Aria.

[WeatherService](../backend/src/main/java/it/aria/meteo/service/WeatherService.java) distingue i casi in cui il provider risponde senza dati.

- Un corpo assente nella ricerca o nelle previsioni produce **502**.
- Una risposta delle previsioni incompleta produce **502**. Le annotazioni Jakarta Bean Validation su `Forecast` richiedono le sezioni `current`, `hourly` e `daily`, i campi essenziali e le serie non vuote.
- Una risposta di ricerca valida senza `results`, oppure con `results: []`, produce **200** con `[]`: la ricerca non ha trovato città. Se invece `results` contiene una città incompleta, per esempio `[{}]`, le annotazioni su `City` fanno produrre **502**.

Questi handler producono JSON anche con `Accept: text/html`. Un'eccezione interna non gestita che arriva a `/error` con richiesta HTML può invece mostrare `5xx.html`. Il prefisso `/api` da solo non garantisce il formato di ogni possibile errore.

### Un solo modello per le risposte 400 e Swagger

[ValidationProblemDetail](../backend/src/main/java/it/aria/meteo/dto/ValidationProblemDetail.java) estende `ProblemDetail`. Eredita i campi standard e dichiara `errors` come `Map<String, List<String>>`. Il costruttore imposta lo stato 400 e il messaggio comune. Entrambi i metodi di `ValidationErrors` restituiscono questa classe.

```java
return new ValidationProblemDetail(errors);
```

Il getter generato da Lombok permette a Jackson di serializzare `errors` al primo livello del JSON. Swagger usa la stessa classe nelle annotazioni `@ApiResponse` delle due operazioni. I gestori di 404, 429, 502 e 503 continuano a restituire `ProblemDetail` perché non hanno errori per campo.

### Perché Swagger nasconde `properties`

Spring espone le proprietà aggiuntive di `ProblemDetail` direttamente alla radice del JSON. Springdoc vede anche il getter Java `getProperties()` e lo interpreta come un campo della risposta. [OpenApiConfig](../backend/src/main/java/it/aria/meteo/config/OpenApiConfig.java) rimuove quel campo dagli schemi di `ProblemDetail` e `ValidationProblemDetail`. La sezione OpenAPI `properties` resta al suo posto perché contiene l’elenco dei campi, compreso `errors` per il 400. La personalizzazione riguarda solo la documentazione.

`ProblemDetail` descrive il problema. Spring MVC ricava lo stato HTTP da `problem.getStatus()` e seleziona il formato della risposta. Con la configurazione di Aria gli handler producono `application/problem+json` anche nei test con `Accept: text/html`. `ResponseEntity<ProblemDetail>` rimane utile se occorre controllare altri header, per esempio `Retry-After` su un 503. Gli handler di Aria restituiscono direttamente il problema. [ProblemDetailCharset](../backend/src/main/java/it/aria/meteo/exception/ProblemDetailCharset.java) esplicita UTF-8 nel Content-Type delle risposte `application/problem+json`.

## 5. Prova pratica con browser, Postman e curl

Questa tabella riassume le prove HTTP locali. Ogni URL è stato richiesto con tre valori di `Accept`. **Problema JSON** indica `application/problem+json`, **JSON standard** indica `application/json`.

| GET | Stato | `text/html` | `application/json` | `*/*` |
|---|---|---|---|---|
| `/pippo` | 404 | Pagina HTML | JSON standard | JSON standard |
| `/api/pippo` | 404 | Problema JSON | Problema JSON | Problema JSON |
| `/api/forecast?latitude=&longitude=` | 400 | Problema JSON | Problema JSON | Problema JSON |
| `/api/forecast?latitude=-10&longitude=-200` | 400 | Problema JSON | Problema JSON | Problema JSON |
| `/api/forecast?latitude=ciao&longitude=12` | 400 | Problema JSON | Problema JSON | Problema JSON |
| `/api/cities?name=` | 400 | Problema JSON | Problema JSON | Problema JSON |
| `/api/cities?name=x` | 400 | Problema JSON | Problema JSON | Problema JSON |

### Browser

1. Apri [la pagina mancante](https://ariameteo.it/pippo), poi [l'endpoint mancante](https://ariameteo.it/api/pippo).
2. Su desktop apri gli strumenti di sviluppo, seleziona **Rete / Network** e ricarica. Seleziona la richiesta principale, evitando quella per la favicon.
3. In **Headers** confronta `Accept` della richiesta e `Content-Type` della risposta. In **Response** leggi il corpo.
4. Prova [coordinate vuote](https://ariameteo.it/api/forecast?latitude=&longitude=) e [longitudine errata](https://ariameteo.it/api/forecast?latitude=-10&longitude=-200). Controlla quali chiavi compaiono in `errors`.

### Postman

1. Crea una richiesta **GET** verso `https://ariameteo.it/pippo`. Lascia il body vuoto.
2. In **Headers** imposta una sola voce `Accept` con valore `text/html`. Premi **Send**. Controlla lo stato 404, poi usa **Preview** per visualizzare la pagina o **Raw** per leggerne il sorgente.
3. Cambia solo `Accept` in `application/json`. Premi di nuovo **Send**. Rimane il 404, ma nel body trovi `timestamp`, `status`, `error` e `path`.
4. Ripeti i due invii con `https://ariameteo.it/api/pippo`. In entrambi i casi cerca `detail` e `instance`.
5. Passa a `https://ariameteo.it/api/forecast`. In **Params** imposta `latitude` a `-10` e `longitude` a `-200`. Controlla lo stato 400 e `errors.longitude`. Per provare i valori vuoti cancella i valori e lascia attive le due righe.

Per cambiare la rappresentazione richiesta modifica `Accept`. Il `Content-Type` della **richiesta** descrive l'eventuale corpo inviato dal client e non serve per queste GET.

### curl, anche da fish

Usa `-i` per vedere status e header. Le virgolette impediscono alla shell di interpretare `&` nella query.

```sh
curl -sS -i -H 'Accept: text/html' 'https://ariameteo.it/pippo'
curl -sS -i -H 'Accept: application/json' 'https://ariameteo.it/pippo'
curl -sS -i -H 'Accept: text/html' 'https://ariameteo.it/api/pippo'
curl -sS -i -H 'Accept: text/html' 'https://ariameteo.it/api/forecast?latitude=&longitude='
```

Per stampare ogni messaggio su una riga con `jq` ometti `-i`, altrimenti anche gli header finirebbero nel parser JSON.

```sh
curl -sS -H 'Accept: application/json' 'https://ariameteo.it/api/forecast?latitude=-10&longitude=-200' | jq -r '.errors.longitude[]'
```

Risultato atteso — `La longitudine minima è -180`.

### JavaScript nel browser

Dalla console di una pagina di Aria puoi provare una richiesta dalla stessa origine. `fetch` restituisce una risposta anche per 400 e 404. Controlla `ok` e il formato prima di leggere il body.

```js
const response = await fetch('/api/forecast?latitude=-10&longitude=-200');
const type = response.headers.get('content-type') ?? '';
const body = type.includes('json') ? await response.json() : await response.text();
console.log(response.status, response.ok, body);
```

Se Swagger UI mostra `TypeError: Load failed` senza uno stato HTTP leggibile, verifica nella scheda Network se la richiesta è partita. Una pagina HTTPS che tenta una richiesta HTTP può essere bloccata dal browser prima di ricevere un 400. Controlla che l'URL generato usi HTTPS.

## 6. Verifica automatica in locale

Dalla radice del progetto esegui i test del backend con Java 21 e Maven.

```sh
cd backend
mvn test
```

- [ErrorPageTest](../backend/src/test/java/it/aria/meteo/ErrorPageTest.java) avvia un server su porta casuale e controlla le pagine HTML per 400, 404 e 500. Le rotte `/test-richiesta` e `/test-guasto` esistono solo nei test.
- [MissingApiEndpointTest](../backend/src/test/java/it/aria/meteo/MissingApiEndpointTest.java) verifica il 404 API con tre valori di `Accept`.
- [WeatherControllerTest](../backend/src/test/java/it/aria/meteo/WeatherControllerTest.java) verifica i messaggi di validazione e simula gli errori 429, 502 e 503 del provider. Non occorre interrompere il servizio sul server.

[WeatherServiceTest](../backend/src/test/java/it/aria/meteo/service/WeatherServiceTest.java) simula le risposte del provider, incluse quelle assenti o incomplete. [Utf8ResponseTest](../backend/src/test/java/it/aria/meteo/Utf8ResponseTest.java) controlla la codifica e [OpenApiTest](../backend/src/test/java/it/aria/meteo/OpenApiTest.java) verifica la documentazione generata.

Se in produzione il risultato è diverso, confronta lo stesso URL e lo stesso `Accept` con la build locale. Controlla poi la versione dell'immagine Docker in esecuzione e se la risposta proviene dal proxy o da Spring Boot.
