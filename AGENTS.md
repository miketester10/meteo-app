# Repository Guidelines

## Struttura del progetto

Aria è un’app meteo in italiano. In `frontend/src/`, `main.tsx` configura React e Mantine, `App.tsx` gestisce stato e richieste, `Dashboard.tsx` presenta le previsioni. Gli schemi Zod in `weather.ts` verificano le risposte delle API.

Il backend Spring Boot si trova in `backend/src/main/java/it/aria/meteo/`. Mantieni separati controller HTTP, servizi per Open-Meteo, record DTO e configurazione. Il frontend usa percorsi relativi `/api` sia in sviluppo sia nel JAR.

## Sviluppo e build

- Da `frontend/`, esegui `npm ci` per installare le dipendenze dal lockfile e `npm run dev` per avviare Vite sulla porta 5173.
- Da `backend/`, esegui `mvn spring-boot:run` per avviare le API sulla porta 8080.
- Per creare il JAR completo, esegui prima `npm run build` nel frontend e poi `mvn clean package` nel backend.

## Stile e convenzioni

Usa TypeScript strict senza `any`, Prettier e due spazi nel frontend. Usa PascalCase per i componenti React e camelCase per funzioni e variabili. Preferisci Mantine per i controlli e Lucide React per le icone.

In Java usa quattro spazi, record per i DTO, validazione Jakarta e iniezione tramite costruttore con Lombok. Mantieni i metodi brevi. Conserva i commenti utili e spiega in italiano le scelte meno evidenti.

## Test e contratto API

Esegui `npm test` per Vitest e `mvn test` per JUnit. Affianca i file `*.test.ts` ai moduli frontend. Colloca le classi `*Test.java` in `backend/src/test/java/`. Simula le chiamate esterne con Mockito. Verifica risposte valide, parametri non validi e indisponibilità del provider. Quando cambia il contratto, aggiorna Swagger, gli schemi Zod e il README.

## Git e riservatezza

Lavora su branch dedicati. Crea commit mirati con messaggi descrittivi. Nelle pull request indica motivazione, verifiche eseguite, eventuali issue e schermate per le modifiche visive. Escludi dati personali, credenziali, file locali e artefatti di build.
