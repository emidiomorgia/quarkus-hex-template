# Frontend

React 19 · TypeScript · Vite · Tailwind CSS 4 · shadcn/ui (Radix) · TanStack Query e Table · React Router ·
React Hook Form + Zod · Vitest

Interfaccia per gli use case del backend (`src/backend`), ciascuno nella versione **imperativa** (`/api/v1`) e
**reattiva** (`/api/v1/reactive`), più la sezione **DDD + CQS** (`/api/v1/ddd`):

| Menù            | Pagina            | Cosa si può fare                                                                                  |
|-----------------|-------------------|---------------------------------------------------------------------------------------------------|
| CRUD PostgreSQL | Prodotti          | ricerca paginata con filtri (nome, categoria, prezzo min/max, stato) e ordinamento lato server; creazione (POST), modifica (PUT), attiva/disattiva (PATCH), eliminazione (DELETE) |
| CRUD MongoDB    | Fornitori         | come sopra, con filtri per nome, paese, categoria fornita e stato                                  |
| Multithreading  | Category insights | esecuzione di statistiche DB + simulazione Monte Carlo in parallelo, anche con N richieste contemporanee; tempi dei due task, speed-up e storico delle esecuzioni |
| Domain event    | Prenotazioni (solo DDD + CQS) | CRUD delle prenotazioni e registrazione/rettifica delle giacenze; ogni modifica ricarica entrambe le tabelle, così si vede l'effetto del domain event sul secondo aggregato |

Nelle pagine reattive di prodotti e fornitori il pulsante **Stream NDJSON** carica la lista da `GET …/stream`
(`Multi` lato backend), mostrando gli elementi man mano che arrivano.

Gli scenari Kafka non hanno una pagina: il backend non li espone via HTTP. La toolbar rimanda a Redpanda Console.

## Layout

- **Menù laterale**: drawer su phone; su tablet e desktop si comprime a icone (pulsante in alto a sinistra o
  `Ctrl/Cmd+B`).
- **Toolbar**: breadcrumb, ricarica dei dati, stato del backend (`/q/health`, ogni 15 s), link a Swagger UI,
  OpenAPI e Redpanda Console, tema chiaro/scuro/sistema.
- **Tabelle**: su schermi stretti le colonne secondarie sono nascoste e i filtri si aprono con il pulsante *Filtri*.

## Sviluppo

Il frontend in dev richiede il backend su http://localhost:8080. Dalla root del repository (dettagli nel
[README della root](../../README.md#2-sviluppo-del-frontend)):

```bash
docker compose -f docker-compose.dev-runtime.yml up -d --wait               # PostgreSQL, MongoDB, Kafka
(cd src/backend && mvn quarkus:dev -Dquarkus.profile=dev-runtime)            # backend, in un altro terminale
```

Poi, in `src/frontend`:

```bash
npm install
npm run dev          # http://localhost:5173, backend atteso su http://localhost:8080
npm test             # Vitest (jsdom)
npm run lint         # oxlint
npm run format       # prettier
npm run build        # type-check + build in dist/
```

Il backend deve consentire l'origine del frontend via CORS: `quarkus.http.cors.origins` in
`application.properties` include già 5173 (Vite), 4173 (`vite preview`) e 3000 (container); in altri ambienti si
imposta `CORS_ORIGINS`.

## Configurazione

| Variabile Vite (`.env.local`) | Variabile del container | Default                 |
|-------------------------------|-------------------------|-------------------------|
| `VITE_API_BASE_URL`           | `API_BASE_URL`          | `http://localhost:8080` |
| `VITE_REDPANDA_CONSOLE_URL`   | `REDPANDA_CONSOLE_URL`  | `http://localhost:8081` |

Sono URL usati dal **browser**. Nel container nginx, all'avvio, `docker/40-runtime-config.sh` li scrive in
`config.js` (`window.__APP_CONFIG__`): la stessa immagine funziona con backend diversi senza ricompilare.

## Docker

```bash
docker build -t catalog-frontend .
docker run -p 3000:80 -e API_BASE_URL=http://localhost:8080 catalog-frontend
```

Oppure dalla root del repository `docker compose up -d --build` avvia frontend (http://localhost:3000), backend e
dipendenze.

## Struttura

```
src
├── App.tsx                      # route: /, /{imperative|reactive}/{products|suppliers|category-insights}, /ddd/reservations
├── main.tsx                     # provider: tema, TanStack Query, router, tooltip, toast
├── components
│   ├── layout/                  # AppLayout, AppSidebar, AppHeader (toolbar), BackendStatus, ThemeToggle
│   ├── data-table/              # DataTable generico (ordinamento server-side) e paginazione
│   └── ui/                      # componenti shadcn/ui generati (npx shadcn add …)
├── features
│   ├── crud/                    # useCrudList, StreamSheet, componenti e mappatura errori condivisi
│   ├── products/                # pagina, colonne, form e schema Zod dei prodotti
│   ├── suppliers/               # idem per i fornitori
│   ├── insights/                # pagina category insights, risultato, storico
│   ├── reservations/            # prenotazioni e giacenze (DDD + CQS)
│   └── home/                    # panoramica
├── lib
│   ├── api/                     # client HTTP, tipi delle API, risorse per modalità, parser NDJSON
│   ├── navigation.ts            # voci del menù (una sorgente per sidebar, breadcrumb e panoramica)
│   ├── config.ts, format.ts
└── test/                        # setup di Vitest e helper
```

Gli errori del backend sono riportati sul campo del form quando possibile: violazioni Bean Validation (400) sul
campo corrispondente, SKU o codice duplicato (409) sul campo chiave. Le regole di dominio violate (422) compaiono come
errore del form.
