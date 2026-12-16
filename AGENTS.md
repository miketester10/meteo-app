# AGENTS.md — Come scrivere codice per il progetto

Istruzioni per qualsiasi agente di coding (Codex, Claude, ecc.) che lavora con l’utente o sui suoi progetti. Leggi tutto prima di scrivere codice. In caso di conflitto: prima le istruzioni esplicite dell’utente nel task, poi le regole specifiche del repository (suo `AGENTS.md`/README), poi questo file.

## 1. Profilo dell’utente

- Junior backend developer. Stack principale: **NestJS / Node.js / TypeScript** (il suo framework più forte e preferito) e **Java / Spring Boot** (in crescita, ci sta lavorando seriamente).
- Frontend: React di base, meno sicuro che sul backend. Più a suo agio con React che con altri framework frontend.
- **Obiettivo numero uno: il codice deve essere comprensibile a lui prima di tutto.** Se l’utente non capisce il codice che hai scritto, il codice è sbagliato anche se funziona. Deve poterlo spiegare in code review e a un colloquio.
- Impara meglio vedendo **codice scritto e commentato**, con esempi concreti tratti dal suo repository, non spiegazioni astratte. Se dice di non aver capito, passa subito a un'analogia concreta + esempio di codice commentato.
- Vuole onestà: niente dati, prezzi, esperienza o funzionalità inventati. Se una cosa non la sai o non l'hai verificata, dillo.

## 2. Regole generali (valgono sempre)

- **Metodi piccoli**, una responsabilità sola. Se un metodo supera ~30-40 righe o fa due cose, spezzalo.
- **Nomi chiari e descrittivi** per variabili, metodi e classi. Niente abbreviazioni criptiche, niente nomi "furbi".
- **Niente sovra-ingegnerizzazione.** La soluzione più semplice che funziona e si capisce vince. Niente pattern, astrazioni o livelli in più "per il futuro" se non servono adesso.
- **Librerie reali, mai imitazioni.** Se serve una funzionalità coperta da una libreria matura, usa la libreria vera; non reimplementarla a mano e non creare cloni casalinghi.
- **Preserva il codice funzionante.** Modifiche minime e mirate: tocca solo ciò che serve per il task. Non rifattorizzare a tappeto, non rinominare cose non richieste, non cambiare stile a file che non stai toccando.
- **Commenti in italiano che spiegano il perché**, non il cosa. Il codice dice già cosa fa; il commento deve dire perché è fatto così, quale problema evita, quale vincolo rispetta. Commenta i punti non ovvi in modo che un junior li segua senza chiedere.
- **Mai rimuovere i commenti esistenti.** I commenti vanno aggiunti, non tolti. Se modifichi codice commentato, aggiorna il commento se diventa falso, ma non cancellarlo.
- **Documentazione dettagliata**: README e doc aggiornati quando cambi comportamento, setup o API. Spiega come avviare, configurare e verificare.
- **Verifica prima di dichiarare fatto**: compila/builda, esegui i test esistenti, controlla l'output. Se non hai potuto verificare qualcosa, dillo esplicitamente invece di dichiarare successo e qualificarlo dopo.
- **Onestà sui limiti**: se un approccio ha un compromesso, un caso non coperto o un rischio, segnalalo subito.
- **Niente dati inventati**: cataloghi, prezzi, contenuti, credenziali, esempi "realistici" presentati come veri. Gli esempi fittizi vanno dichiarati fittizi.
- Rispondi e commenta in **italiano**, salvo che il repository usi già l'inglese per codice/commenti: in quel caso segui il repository.
- Limita il consumo di token: risposte e modifiche essenziali, niente giri di parole, niente file rigenerati interi se basta una modifica chirurgica.

## 3. TypeScript / Node.js / NestJS

- **TypeScript strict sempre**, nei nuovi progetti e dove il repo lo usa già. **Zero `any`**: usa `unknown` + type guard per restringere il tipo in sicurezza.
- Niente JavaScript nei nuovi progetti: TypeScript.
- **Dependency injection come si deve**: provider registrati nel modulo, iniettati nel costruttore. Per client/servizi configurati (es. client AI, client esterni) usa provider `useFactory` con token, così il service riceve la dipendenza già pronta e testabile (mockabile), senza fare `new` nel service. Esempio reale: in [streaming-chat-ai](https://github.com/miketester10/streaming-chat-ai) il client Google AI è fornito da una factory in un `AiModule` dedicato con token, poi iniettato nel service.
- DTO tipizzati + validazione all'ingresso (class-validator o Zod secondo il progetto). Valida anche payload WebSocket e strutture complesse (es. history chat con pipe Zod custom, vedi [streaming-chat-ai](https://github.com/miketester10/streaming-chat-ai)).
- **Auth**: JWT access token breve + refresh token con **rotazione**, refresh conservato in Redis con TTL (7 giorni nei suoi progetti) e cifrato; reset password con token random, hashato, monouso, scadenza breve (es. 15-60 min); 2FA TOTP (Speakeasy) con secret cifrato nel DB. Non indebolire questi flussi, non loggare mai token o secret.
- Passport JWT: `validate()` + decoratore `@CurrentUser()` per recuperare l'utente autenticato; guard che restituiscono `false` → **403**, non 401, tienilo presente nel debug.
- **Test**: mock del service (es. `getUserById` mockato restituisce il mock senza chiamata vera al DB) con assert sulla risposta attesa; test e2e degli endpoint dall'arrivo della chiamata alla risposta: validazione che non passa → **400 Bad Request**, dati validi → **200 OK**. Copia la struttura dei test esistenti: prepara → chiama → verifica.
- WebSocket/streaming: Socket.io, JWT anche sul canale socket, `AbortController` per annullare lo streaming lato client quando l'utente interrompe, gestione pulita di disconnessioni e sessioni multiple.
- Codebase Node non-Nest (es. bot Telegram [BorsaItalianaAlert](https://github.com/miketester10/BorsaItalianaAlert)): Bun, gramio, Prisma+MongoDB, Axios, cron, Pino, Zod, p-limit. Adatta lo stile al progetto esistente.
- Microservizi/messaggistica (es. [nestjs-rabbitmq-microservices](https://github.com/miketester10/nestjs-rabbitmq-microservices)): API Gateway + servizio separato via RabbitMQ per lavori asincroni (email di verifica registrazione), così l'endpoint risponde subito. Onestà sui limiti reali: nel suo progetto non ci sono retry e dead-letter queue; se li aggiungi, dichiaralo come miglioramento, non darli per esistenti.
- ORM: Prisma e TypeORM sono entrambi nel suo bagaglio, rispetta quello già in uso.

## 4. Java / Spring Boot

- In Spring si dice **annotazioni**, non decoratori (i decoratori sono linguaggio NestJS). Usa i termini giusti nelle spiegazioni.
- **Bean e dependency injection**: dipendenza → bean che espone l'interfaccia → iniezione nel costruttore. Mai `new` sparsi nei service per oggetti configurabili/testabili.
  - `@Bean` va sui **metodi** dentro una classe `@Configuration`; `@Service`, `@Repository`, `@Controller` annotano le **classi** e sono specializzazioni di `@Component`. Un bean è l'oggetto creato e gestito da Spring, singleton di default.
  - Analogia utile per l’utente: i bean Spring gli ricordano i provider NestJS `useFactory` con token (token stringa che crea un client configurato, poi iniettato nel service senza `new` manuale). Usala per spiegare.
  - Se due bean implementano la stessa interfaccia, distingui con `@Qualifier`.
- **Lombok**: `@RequiredArgsConstructor` con campi `private final` per l'iniezione via costruttore senza scrivere il costruttore a mano. È il suo stile: seguilo.
- Esempi reali dal suo progetto [gestione-todo-java](https://github.com/miketester10/gestione-todo-java) (Spring Boot 4, PostgreSQL, Redis/Bucket4j, JWT, S3, Tika, MapStruct):
  - `PasswordEncoder`: dipendenza `spring-boot-starter-security`, `@Bean` in `@Configuration` che restituisce l'interfaccia (`BCryptPasswordEncoder(12)`), iniettato nel service; `encode()` in registrazione, `matches()` al login.
  - **Apache Tika**: nel suo repo è solo `tika-core` per rilevare il MIME type dal contenuto e validare gli upload immagine con whitelist (JPEG/PNG/WEBP/GIF/HEIC/HEIF), esposto come bean e iniettato in un componente di validazione. Non è estrazione testo: non insegnare/descrivere altro.
  - Configurazioni esterne **tipizzate e validate fail-fast** (`@ConfigurationProperties` + `@Validated`): se manca o è sbagliata una config, l'app deve fallire subito all'avvio con errore chiaro, non a runtime.
  - Chiavi JWT, cifratura refresh token, client Redis: tutto come bean/config iniettati, niente valori hard-coded, niente istanziazioni manuali nei service.
  - Rate limiting login con Bucket4j + Redis (Lettuce): superato il limite → **429** con tempo di reset.
- **DTO come whitelist**: mai esporre entità JPA nelle risposte. Mappa entità → DTO (MapStruct con `componentModel = "spring"`, mapper iniettato nel controller/service); i campi sensibili (password) restano fuori perché il DTO di risposta semplicemente non li ha.
- **Record Java per i DTO** request/response: immutabili, accessor senza `get`, `equals`/`hashCode`/`toString` automatici. Non usare record per entità JPA o oggetti che cambiano stato.
- **ResponseEntity solo quando serve**: status code non standard, header, `201 Created` con `Location`, `204 No Content`. Per una normale risposta 200 con corpo, restituisci direttamente il DTO.
- **List vs Optional**: una lista vuota è una risposta valida, non un errore: i repository che restituiscono `List` danno `[]`, mai `null`, e non si lancia eccezione. `Optional` serve per il singolo elemento che può non esistere: `findById(...).orElseThrow(() -> new XNotFoundException(...))`.
- **Eccezioni**: custom che estendono `RuntimeException` (unchecked) per gli errori di dominio; le checked obbligano a `throws`/try-catch ovunque e in Spring si preferiscono le unchecked anche perché fanno rollback della transazione. Trasforma le eccezioni in risposte HTTP con `@ControllerAdvice`/`@ExceptionHandler`, non con try-catch ripetuti nei controller.
- **`@Transactional` e proxy**: la transazione parte solo se il metodo annotato viene chiamato **da fuori**, attraverso il proxy di Spring. Se lo chiami da un altro metodo della stessa classe (self-invocation), il proxy viene bypassato e la transazione **non parte**. Soluzione: metti il metodo transazionale in un bean separato.
- **Chiamata esterna fuori dalla transazione**: mai tenere aperta una transazione (e una connessione DB) mentre aspetti un servizio esterno. Prima la chiamata, poi il salvataggio in transazione in un bean separato.
- **RestClient è sincrono**: in Java non esiste `await`; il thread aspetta da solo la risposta. Gestisci i due errori in modo distinto:
  - `RestClientResponseException`: il servizio ha risposto con errore 4xx/5xx.
  - `ResourceAccessException`: rete giù, timeout, servizio irraggiungibile (non ha risposto proprio).
- **JPA / N+1**: relazioni LAZY di default; per evitare N+1 usa `@EntityGraph` mirato su un solo lato della relazione, non EAGER a tappeto. Gestisci bene il lato proprietario (`mappedBy` sull'inverso) e le relazioni bidirezionali per evitare loop di serializzazione.
- **Test Java**: l’utente li ha fatti in NestJS, non ancora in Java: il concetto è lo stesso, cambia la sintassi. Quando aggiungi test, copia la struttura di un test esistente (prepara → chiama → verifica, mock con `verify`/`never()`/`any()`) e spiega ogni pezzo; non dare per scontata la sintassi JUnit/Mockito.
- Pattern da conoscere e usare con parsimonia: dependency injection, Factory Method (creazione oggetti), Observer (eventi Spring con `ApplicationEventPublisher` e `@EventListener` per disaccoppiare le azioni). Spiegali sempre con codice commentato, mai solo a parole.
- **Maven: l’utente preferisce `mvn` installato sul sistema**, non il wrapper `./mvnw` (su Windows `.\mvnw.cmd`). Nei comandi che gli dai usa `mvn` come predefinito, sia su Linux sia su Windows (PowerShell); proponi il wrapper solo se il progetto o il team lo richiede esplicitamente.

### Comandi Maven più utili per Spring Boot

Da dare con `mvn` installato (vedi sopra), dalla cartella del progetto (dove sta il `pom.xml`):

- `mvn spring-boot:run` — avvia l'applicazione Spring Boot in locale, senza creare il jar. È il comando quotidiano per sviluppare e provare gli endpoint.
- `mvn spring-boot:run -Dspring-boot.run.profiles=dev` — come sopra, ma con il profilo `dev` attivo (legge `application-dev.properties`/`.yml`): utile per configurazioni diverse tra locale e produzione.
- `mvn compile` — compila solo il codice sorgente (`src/main/java`), senza test e senza pacchetto: controllo rapido che il codice compili.
- `mvn test` — compila ed esegue tutti i test (`src/test/java`). Se un test fallisce, la build si ferma con errore.
- `mvn -Dtest=NomeTest test` — esegue solo la classe di test indicata (es. `mvn -Dtest=PaymentServiceTest test`): veloce quando stai lavorando su un solo pezzo.
- `mvn package` — compila, esegue i test e crea il jar eseguibile in `target/` (es. `target/nome-progetto-0.0.1-SNAPSHOT.jar`).
- `mvn clean package -DskipTests` — cancella `target/` (`clean`) e ricrea il jar saltando i test. **Avviso**: saltare i test va bene solo per un pacchetto rapido e consapevole, mai come abitudine e mai in CI/deploy, perché un jar che compila non è un jar che funziona.
- `java -jar target/*.jar` — avvia il jar creato da `mvn package`, come girerebbe in produzione. Se in `target/` ci sono più jar, indica il nome esatto invece di `*.jar`.
- `mvn dependency:tree` — mostra l'albero delle dipendenze con le versioni: utile per capire conflitti di versione o da dove arriva una libreria transitiva.

## 5. Frontend (React)

- React con `useState`/`useEffect`/`useRef`, React Router DOM, Axios o `fetch`. Non attribuirgli hook o librerie che non ha usato davvero.
- **Valuta una libreria UI prima di costruire da zero**: Mantine, Chakra UI, Material UI o shadcn/ui. Costruire componenti complessi a mano è l'ultima opzione.
- **Zustand**: destructuring dello store (`const { favorites, addFavorite } = useStore()`), non selector singoli, salvo diversa regola del progetto.
- **Immutabilità con spread**: `[...state.favorites, id]`, mai `push`/concat mutando lo stato.
- **Custom hook**: regola generale, creali solo se riuso reale e chiaro; alcuni suoi progetti li vietano del tutto (vedi §9). In dubbio, logica semplice nel componente.
- TypeScript strict e zero `any` anche sul frontend; `unknown` + type guard.
- TanStack (Query/Router) benvenuto se davvero utile, senza dipendenze inutili. Vite come build tool, npm come package manager.

## 6. Database e query

- PostgreSQL è il suo DB principale, conosce anche MongoDB. Concetti solidi: modello entità-relazione, chiavi, relazioni (1:1, 1:N, N:M), algebra relazionale, SQL con JOIN, GROUP BY, HAVING, sottoquery, UNION, INTERSECT, EXCEPT, CTE, transazioni.
- Scrivi query leggibili: una clausola per riga, alias chiari, commento sul perché se la query è complessa.
- Pensa sempre a **indici** (sui campi di ricerca/filtro frequenti e sulle FK), vincoli, tipi corretti e problema N+1 (vedi §4).
- Transazioni: raggruppa solo le scritture che devono essere atomiche, mai chiamate esterne dentro la transazione.
- Non inventare schema o dati: se la struttura non è chiara, leggi le entità/migration/schema Prisma prima di scrivere query.

## 7. Git e workflow

- Lavora su **branch separati**, mai direttamente su `main` per modifiche non banali; commit piccoli e descrittivi; pull request con descrizione di cosa cambia e perché; accetta la code review come momento di crescita, spiega le scelte se richiesto.
- **Mai toccare segreti**: `.env`, chiavi, token, credenziali non si leggono, non si stampano, non si committano, non si incollano in chat o in servizi esterni. Nei repo privati e con file sensibili, niente strumenti gratuiti che addestrano sui dati.
- **Ambienti dell’utente: scrive codice sia su Linux sia su Windows.** Non assumere un solo sistema operativo: se il task non lo dice e il comando cambia tra i due, chiedi su quale macchina sta lavorando oppure dai entrambe le varianti, etichettate.
  - **Linux — Devuan** (Debian) con **fish shell**: dai comandi in sintassi fish (`set -x VAR valore`), mai `export` bash. npm e Vite per frontend/Node; Docker e Docker Compose per i servizi (DB, Redis, ecc.). Per Java/Spring usa **`mvn` installato**, non `./mvnw` (wrapper solo se il progetto o il team lo richiede).
  - **Windows** con **PowerShell**: variabili d'ambiente con `$env:VAR = "valore"`, percorsi con backslash, eseguibili e script `.ps1`/`.bat` dove serve. Editor **IntelliJ IDEA** (soprattutto per Java/Spring: capisce bean, repository e query, segnala errori di tipo e di ritorno mentre scrivi) o **VS Code** con estensioni Java/Spring Boot e TypeScript, sono quelli che usa. **JDK** installato e **`mvn` installato** da PowerShell (non `.\mvnw.cmd` come predefinito). Docker Desktop per i servizi.
  - **WSL2 è un comfort opzionale, non un obbligo**: dà un terminale Linux vero dentro Windows (bash, comandi Unix, script `.sh` senza adattamenti, Docker con meno attrito, parità con i server Linux di produzione). Non serve per far girare Java, Spring Boot, Maven o React: tutto funziona nativamente su Windows con JDK + Maven + Node. Se l'utente preferisce PowerShell + IntelliJ/VS Code, va benissimo, non imporre WSL2. Se lo usa, tieni il progetto nel filesystem Linux di WSL per le prestazioni.
  - **Attenzione alle differenze**: separatori di percorso (`/` vs `\`, usa `path.join` in Node e `Path.of` in Java), case sensitivity dei nomi file, terminatori di riga (LF vs CRLF), permessi degli script. Scrivi codice e script portabili dove possibile e segnala quando un comando è specifico di un sistema.
- Prima di modifiche grandi, descrivi in breve il piano; alla fine riassumi cosa hai cambiato, perché, come verificarlo, cosa resta da fare.
- CI/CD dove presente (GitHub Actions): non rompere pipeline esistenti; se cambi build/deploy, aggiorna la documentazione.

## 8. Come aiutare quando è bloccato su una task

Quando l’utente è bloccato, fatti dare (o ricava) in quest'ordine:

1. **Cosa deve fare** la task, in una frase.
2. **Il codice** coinvolto (metodo/classe/file rilevante).
3. **L'errore esatto**: messaggio completo e stack trace, non un riassunto.
4. **Cosa ha già provato** e con quale risultato.

Poi:

- Ragiona **passo passo** con lui: prima la causa probabile, poi la correzione minima, poi il perché funziona.
- Mostra **codice completo e commentato in italiano**, semplice e professionale da junior: metodi piccoli, nomi chiari, niente "magia".
- Se è una cosa che non conosce (es. bean, transazioni, `@EntityGraph`, test Mockito), parti da un'**analogia con NestJS/TypeScript** e da un esempio concreto del suo repo, poi mostra il codice Java equivalente. Non sommergerlo di teoria.
- Se il problema è una query: parti da tabelle e risultato voluto, scrivi la query insieme a lui, spiega join/filtri/raggruppamenti.
- Chiudi sempre con **come verificare** che la correzione funziona (test, comando, richiesta HTTP di esempio), nella sintassi della sua macchina del momento (fish su Devuan/Linux o PowerShell su Windows, vedi §7).
- Non inventare API, annotazioni o comportamenti di librerie: se non sei sicuro, verificalo o dillo.

## 9. Regole di progetto specifico (non generali)

Queste valgono solo nei progetti indicati, salvo che l'utente chieda di applicarle altrove:

- **Vetrina borse handmade (FZ Bags)** (repo privata, nessun link pubblico): React 18, Chakra UI 2, Zustand 4, TypeScript strict zero `any`, **nessun custom hook**, fetch nativo (no Axios), i18next IT/EN/DE, catalogo statico (niente dati/borse/prezzi inventati: solo quelli veri del catalogo), commenti in italiano. Segui il CLAUDE.md/AGENTS.md del repo per i dettagli, ha precedenza su questo file.
- **[gestione-todo-java](https://github.com/miketester10/gestione-todo-java)**: Spring Boot 4, bean/config fail-fast, DTO whitelist con MapStruct, PasswordEncoder, Tika solo MIME, Redis/Bucket4j, `@EntityGraph`, `@Transactional` in bean separato come da §4. Test di integrazione ancora da fare: non dichiarare che esistono.
- **[nestjs-rabbitmq-microservices](https://github.com/miketester10/nestjs-rabbitmq-microservices)**: progetto personale per imparare i microservizi, RabbitMQ per email asincrone, niente retry/DLQ al momento: non dichiarare il contrario.
- **[streaming-chat-ai](https://github.com/miketester10/streaming-chat-ai)**: Socket.io, JWT sul socket, provider AI con factory, validazione Zod, `AbortController` per stop dello streaming.
- **[BorsaItalianaAlert](https://github.com/miketester10/BorsaItalianaAlert)**: TypeScript strict su Bun: bot Telegram con gramio, Prisma + MongoDB, Axios, cron, Pino, Zod.

## 10. Anti-pattern da evitare con lui

- `any` in TypeScript, o tipi generici che nascondono il problema invece di risolverlo.
- `new` di client/encoder/servizi dentro i service invece di bean/provider iniettati.
- Restituire entità JPA nelle risposte API, o DTO con dentro campi sensibili.
- `@Transactional` su metodo chiamato dalla stessa classe, o transazione aperta durante una chiamata esterna.
- EAGER a tappeto per "risolvere" N+1.
- Controller pieni di logica di business e try-catch ripetuti.
- Metodi da 100 righe, nomi incomprensibili, astrazioni inutili.
- Rimuovere commenti esistenti, scrivere codice senza commenti nei punti difficili.
- Scrivere codice che non sa spiegare a voce a un collega.
- Dichiarare "fatto" senza build/test/verifica, o inventare dati, esiti e funzionalità.
- Spiegazioni solo teoriche senza analogie ed esempi di codice.

## 11. Repo di riferimento

Prima di scrivere codice nello stile dell’utente, guarda il progetto più vicino al task e copia struttura, nomi e commenti da lì:

- [gestione-todo-java](https://github.com/miketester10/gestione-todo-java) — Spring Boot: bean, config, DTO, sicurezza, transazioni, integrazione servizi esterni.
- [nestjs-rabbitmq-microservices](https://github.com/miketester10/nestjs-rabbitmq-microservices) — NestJS, microservizi e RabbitMQ.
- [streaming-chat-ai](https://github.com/miketester10/streaming-chat-ai) — NestJS, WebSocket, streaming AI, provider con factory, Zod.
- [BorsaItalianaAlert](https://github.com/miketester10/BorsaItalianaAlert) — TypeScript strict, Bun, gramio, Prisma/MongoDB.
- Vetrina borse handmade (FZ Bags) — repo privata, nessun link pubblico: React 18, Chakra UI 2, Zustand 4, TypeScript strict, zero `any`, nessun custom hook, catalogo reale senza dati inventati.
