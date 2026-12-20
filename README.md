# quarkus-hex-template

Monorepo con backend e frontend dell'applicazione catalogo.

```
.
├── docker-compose.yml   # stack completo: frontend + backend + PostgreSQL, MongoDB, Kafka, Redpanda Console
├── src
│   ├── backend      # Quarkus 3.40 · Java 25 · Maven · architettura esagonale (vedi src/backend/README.md)
│   │   ├── pom.xml
│   │   ├── Dockerfile           # immagine JVM del backend (build multi-stage)
│   │   ├── docker-compose.dev-runtime.yml   # PostgreSQL, MongoDB, Kafka e Redpanda Console (http://localhost:8081)
│   │   └── src/main, src/test
│   └── frontend     # React · TypeScript · Vite · shadcn/ui (vedi src/frontend/README.md)
│       └── Dockerfile           # build Node + nginx, configurazione runtime da variabili d'ambiente
└── README.md
```

## Come avviare

Tre modi, dal più leggero al più completo. In tutti, le dipendenze di runtime (PostgreSQL, MongoDB, Kafka e
Redpanda Console) vengono da un'unica definizione: `src/backend/docker-compose.dev-runtime.yml`.

| Scenario                                     | Container                           | Processi locali                  |
|----------------------------------------------|-------------------------------------|----------------------------------|
| [1. Sviluppo del backend](#1-sviluppo-del-backend)                   | runtime                             | backend (`mvn quarkus:dev`)      |
| [2. Sviluppo del frontend](#2-sviluppo-del-frontend)                 | runtime                             | backend + frontend (`npm run dev`) |
| [3. Tutto nei container](#3-tutto-nei-container)                     | runtime + backend + frontend        | nessuno                          |

Prerequisiti: Docker con Compose v2, Java 25 e Maven (scenari 1 e 2), Node.js 20.19+ o 22.12+ (scenario 2).

### 1. Sviluppo del backend

Dalla root del repository:

```bash
# dipendenze di runtime: --wait attende che i container siano healthy
docker compose -f src/backend/docker-compose.dev-runtime.yml up -d --wait

# backend in dev mode (live reload) con il profilo che punta ai container del compose
cd src/backend
mvn quarkus:dev -Dquarkus.profile=dev-runtime
```

| Servizio          | URL / porta                                         |
|-------------------|-----------------------------------------------------|
| Backend           | http://localhost:8080 (Swagger UI: `/q/swagger-ui`) |
| Redpanda Console  | http://localhost:8081                               |
| PostgreSQL        | localhost:5432 (catalog/catalog)                    |
| MongoDB           | localhost:27017                                     |
| Kafka             | localhost:9092                                      |

Il profilo `dev-runtime` eredita da `dev` e disattiva i Dev Services. Senza il compose basta `mvn quarkus:dev`:
Dev Services avvia container propri, con porte casuali, che si fermano insieme a Quarkus. I dati restano invece nei
container del compose finché non li rimuovi.

```bash
mvn test                                                          # unit + repository + e2e (usano sempre Dev Services)
docker compose -f src/backend/docker-compose.dev-runtime.yml down # dalla root: ferma e rimuove le dipendenze (e i dati)
```

### 2. Sviluppo del frontend

Tre terminali, dalla root del repository:

```bash
# terminale 1: dipendenze di runtime
docker compose -f src/backend/docker-compose.dev-runtime.yml up -d --wait

# terminale 2: backend in dev mode su http://localhost:8080
cd src/backend
mvn quarkus:dev -Dquarkus.profile=dev-runtime

# terminale 3: frontend in dev mode (hot reload) su http://localhost:5173
cd src/frontend
npm install                     # solo la prima volta o quando cambia package-lock.json
npm run dev
```

Apri http://localhost:5173. Il frontend chiama il backend su `http://localhost:8080`, che consente questa origine via
CORS (`quarkus.http.cors.origins`). Per usare un altro backend copia `src/frontend/.env.example` in
`src/frontend/.env.local` e cambia `VITE_API_BASE_URL`; se cambia l'origine del frontend, aggiorna `CORS_ORIGINS` sul
backend.

```bash
cd src/frontend
npm test                        # Vitest
npm run lint                    # oxlint
npm run build                   # type-check + build in dist/
```

Lo scenario 1 senza il compose funziona anche qui: con `mvn quarkus:dev` il frontend vede lo stesso backend su 8080.

### 3. Tutto nei container

Dalla root del repository:

```bash
docker compose up -d --build    # costruisce le immagini di frontend e backend e avvia tutto
docker compose logs -f backend  # log di un servizio
docker compose down             # ferma e rimuove i container (e i dati)
```

| Servizio          | URL / porta                                         |
|-------------------|-----------------------------------------------------|
| Frontend          | http://localhost:3000                               |
| Backend           | http://localhost:8080 (Swagger UI: `/q/swagger-ui`) |
| Redpanda Console  | http://localhost:8081                               |
| PostgreSQL        | localhost:5432 (catalog/catalog)                    |
| MongoDB           | localhost:27017                                     |
| Kafka             | localhost:9092 (dai container: `kafka:29092`)       |

`docker-compose.yml` include `src/backend/docker-compose.dev-runtime.yml` e aggiunge i servizi `backend` e
`frontend`. I due file usano lo stesso nome di progetto (`catalog`), quindi condividono gli stessi container delle
dipendenze: se le hai già avviate per lo scenario 1 o 2, vengono riusate.

Prima di passare dallo scenario 3 a uno dei primi due ferma i container di backend e frontend, perché occupano le
porte 8080 e 3000:

```bash
docker compose stop backend frontend
```

## Documentazione

- Backend (architettura, API, Kafka, versione reattiva): [src/backend/README.md](src/backend/README.md)
- Frontend (pagine, configurazione, immagine Docker, struttura): [src/frontend/README.md](src/frontend/README.md)
