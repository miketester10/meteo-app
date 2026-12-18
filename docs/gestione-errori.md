# Aria · Come Spring Boot gestisce gli errori

Apri [`/pippo`](https://ariameteo.it/pippo) e [`/api/pippo`](https://ariameteo.it/api/pippo) in due schede. Entrambe le richieste restituiscono **404**. La prima mostra una pagina di Aria, la seconda un documento JSON che spiega quale endpoint manca. La differenza nasce nel metodo `MissingApiEndpoint.notFound()`.

Questa guida descrive le richieste GET che raggiungono Spring Boot. Per riprodurre gli esempi usa una build che includa le PR [#6](https://github.com/miketester10/meteo-app/pull/6) e [#7](https://github.com/miketester10/meteo-app/pull/7). I link pubblici dipendono dalla versione installata sul server.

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

Con `GET /api/forecast?latitude=&longitude=` Spring trova il metodo in [WeatherController.java](../backend/src/main/java/it/aria/meteo/controller/WeatherController.java). Il controller riceve gli errori in `BindingResult` e interrompe la richiesta prima di chiamare `WeatherService`.

```mermaid
flowchart TD
    A["GET /api/forecast"] --> B["Spring individua il metodo"]
    B --> C["Associa le stringhe a ForecastRequest"]
    C --> D{"Entrambe le coordinate sono valide?"}
    D -->|No| E["BindException"]
    E --> F["ValidationErrors · 400 JSON con errors"]
    D -->|Sì| G["Il controller chiama WeatherService"]
    G --> H{"Esito della chiamata a Open-Meteo"}
    H -->|Successo| I["200 · dati meteo"]
    H -->|Irraggiungibile| J["ProviderErrors · 503 JSON"]
    H -->|Altro errore RestClientException| K["ProviderErrors · 502 JSON"]
```

Nel parametro `@Valid @ParameterObject @ModelAttribute ForecastRequest request` ogni annotazione ha un compito.

- `@ModelAttribute` associa i valori della query alle due stringhe di [ForecastRequest](../backend/src/main/java/it/aria/meteo/dto/ForecastRequest.java). Il costruttore rimuove gli spazi esterni e conserva quelli interni per poterli rifiutare.
- `@Valid` attiva `@NotBlank` per i campi obbligatori. Spring raccoglie gli errori in `BindingResult`. Il controller passa lo stesso oggetto a `request.validate(errors)` per verificare formato e limiti. Ogni chiamata a `errors.rejectValue` registra un errore sul campo e permette di verificare anche l’altro. Se ci sono errori, il controller solleva `BindException`. Lo stesso handler gestisce anche `MethodArgumentNotValidException`, una sottoclasse che Spring usa per `/api/cities`. Il controller converte i valori in `double` solo dopo la validazione.
- `@ParameterObject` serve a springdoc per documentare i singoli parametri in Swagger.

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

Ogni chiave identifica un campo. Per `latitude=ciao` il validatore registra il messaggio sul formato numerico. Per `latitude=91` registra il messaggio sul limite massimo.

In [CitySearchRequest](../backend/src/main/java/it/aria/meteo/dto/CitySearchRequest.java) un nome vuoto viola sia `@NotBlank` sia `@Size`. Alla prima violazione `computeIfAbsent` crea una lista per `name`. Alla seconda recupera la stessa lista. Ogni `add` conserva un messaggio, senza sovrascrivere il precedente. L'ordine delle violazioni può cambiare.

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

`status` è il codice HTTP, `title` il titolo generale, `detail` la spiegazione specifica e `instance` il percorso della richiesta. Nei risultati locali `instance` non include la query. Il campo opzionale `type` è omesso in questi esempi e il valore implicito è `about:blank`.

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

### Due coordinate non valide

Con `GET /api/forecast?latitude=91&longitude=-181` lo stato è 400 e la proprietà `errors` contiene entrambi i campi.

```json
{
  "latitude": ["La latitudine massima è 90"],
  "longitude": ["La longitudine minima è -180"]
}
```

Con `?latitude=NaN&longitude=` la latitudine riceve il messaggio sul formato e la longitudine quello sul campo obbligatorio. Sono ammessi segno e punto decimale. Spazi interni, virgole, esponenti, suffissi e numeri esadecimali sono rifiutati. I limiti sono inclusivi. Per verificarlo esegui `mvn -Dtest=WeatherControllerTest,OpenApiTest test` da `backend/` e consulta i parametri in Swagger UI.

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

| Eccezione | Stato | `detail` |
|---|---|---|
| `ResourceAccessException` | 503 Service Unavailable | Open-Meteo irraggiungibile |
| Altra `RestClientException` gestita | 502 Bad Gateway | Risposta di Open-Meteo non valida |

Questi handler producono JSON anche con `Accept: text/html`. Un'eccezione interna non gestita che arriva a `/error` con richiesta HTML può invece mostrare `5xx.html`. Il prefisso `/api` da solo non garantisce il formato di ogni possibile errore.

### Perché restituire direttamente `ProblemDetail`

```java
var problem = ProblemDetail.forStatusAndDetail(
    HttpStatus.BAD_REQUEST, "Uno o più parametri non sono validi"
);
problem.setProperty("errors", errors);
return problem;
```

`ProblemDetail` descrive il problema. Spring MVC ricava lo stato HTTP da `problem.getStatus()` e seleziona il formato della risposta. Con la configurazione di Aria gli handler producono `application/problem+json` anche nei test con `Accept: text/html`. `ResponseEntity<ProblemDetail>` rimane utile se occorre controllare altri header, per esempio `Retry-After` su un 503. Nei tre handler attuali ripetere lo status e impostare manualmente il formato sarebbe ridondante.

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
mvn -Dtest=ErrorPageTest,MissingApiEndpointTest,WeatherControllerTest test
```

- [ErrorPageTest](../backend/src/test/java/it/aria/meteo/ErrorPageTest.java) avvia un server su porta casuale e controlla le pagine HTML per 400, 404 e 500. Le rotte `/test-richiesta` e `/test-guasto` esistono solo nei test.
- [MissingApiEndpointTest](../backend/src/test/java/it/aria/meteo/MissingApiEndpointTest.java) verifica il 404 API con tre valori di `Accept`.
- [WeatherControllerTest](../backend/src/test/java/it/aria/meteo/WeatherControllerTest.java) verifica i messaggi di validazione e simula gli errori 502 e 503 del provider. Non occorre interrompere il servizio sul server.

Se in produzione il risultato è diverso, confronta lo stesso URL e lo stesso `Accept` con la build locale. Controlla poi la versione dell'immagine Docker in esecuzione e se la risposta proviene dal proxy o da Spring Boot.
