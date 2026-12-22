# catalog-hex-basic — Hexagonal Architecture: livello 1 e sezione DDD + CQS

Quarkus 3.40 LTS · Java 25 · Maven · PostgreSQL · Flyway · MongoDB · Kafka · Hibernate Reactive · Mutiny · OpenAPI · SmallRye Health · MapStruct · Lombok

Due risorse con gli stessi casi d'uso (ricerca paginata, dettaglio, POST, PUT, PATCH, DELETE) e la stessa
struttura esagonale, ma con persistenza diversa:

| Risorsa   | Endpoint            | Driven adapter                              | Store      |
|-----------|---------------------|---------------------------------------------|------------|
| Product   | `/api/v1/products`  | `adapter/out/persistence/jpa` (Hibernate ORM Panache) | PostgreSQL |
| Supplier  | `/api/v1/suppliers` | `adapter/out/persistence/mongo` (MongoDB Panache)     | MongoDB    |

Un terzo use case, **Category insights** (`GET /api/v1/category-insights/{category}`), mostra la concorrenza:
una lettura da PostgreSQL e un calcolo CPU bound partono in parallelo, vengono attesi entrambi e i risultati sono
aggregati in un'unica risposta (vedi [Concorrenza: Category insights](#concorrenza-category-insights)).

Il confronto mostra il punto dell'architettura esagonale: dominio, port, application service e adapter REST
hanno la stessa forma; la tecnologia di persistenza è confinata nel proprio adapter di uscita.

Ogni scenario esiste in due versioni, su controller dedicati: **bloccante** (`/api/v1/...`, Hibernate ORM, JDBC,
worker thread) e **reattiva** (`/api/v1/reactive/...`, Hibernate Reactive, MongoDB reattivo, `Uni`/`Multi`, event
loop). Le due versioni condividono dominio, command/query/result, request/response, mapper e dati (stessa tabella,
stessa collection); cambiano solo port, service e adapter (vedi [Stack reattivo](#stack-reattivo)).

La sezione **DDD + CQS** (`/api/v1/ddd/...`, prenotazioni e giacenze) mostra il livello successivo: aggregati con
comportamento, domain service, command/query bus asincrono e domain event nella stessa transazione (vedi
[DDD + CQS](#ddd--cqs-prenotazioni-e-giacenze)). Gli altri esempi restano volutamente al livello 1.

Product scambia anche **integration event** con altri microservizi via Kafka: un consumer crea prodotti a partire
dall'evento `ProductImported` e ogni creazione di prodotto pubblica `ProductCreated` (vedi [Messaggistica Kafka](#messaggistica-kafka)).

## Struttura

```
src/main/java/com/example/catalog
├── domain
│   ├── model/Product.java, Supplier.java         # modelli senza comportamento (no DDD)
│   └── exception/                                # ProductNotFound, DuplicateSku, SupplierNotFound, DuplicateSupplierCode
├── application
│   ├── port/in/ProductUseCase.java               # interfacce degli application service (driving port)
│   ├── port/in/SupplierUseCase.java
│   ├── port/in/ImportProductUseCase.java         # driving port per gli integration event in ingresso
│   ├── port/in/CategoryInsightsUseCase.java      # driving port del terzo use case
│   ├── port/out/ProductRepository.java           # interfacce della persistenza (driven port)
│   ├── port/out/SupplierRepository.java
│   ├── port/out/ProductEventPublisher.java       # driven port per gli integration event in uscita
│   ├── port/out/CategoryStatisticsReader.java    # driven port in sola lettura (+ record CategoryStatistics)
│   ├── port/out/Product|SupplierSearchCriteria.java
│   ├── command/                                  # Create/Replace/Patch/Delete{Product,Supplier}Command, ImportProductCommand
│   ├── query/                                    # Get{Product,Supplier}ByIdQuery, Search{Products,Suppliers}Query, GetCategoryInsightsQuery
│   ├── dto/ProductResult.java, SupplierResult.java, CategoryInsightsResult.java
│   ├── simulation/                               # DemandSimulator + MonteCarloDemandSimulator (calcolo CPU bound)
│   ├── exception/InsightsTimeoutException.java   # eccezione applicativa (non di dominio) -> 503
│   ├── pagination/                               # PageRequest, PageResult, SortDirection (condivisi)
│   ├── mapper/                                   # {Product,Supplier}{Result,Command}Mapper (MapStruct)
│   ├── service/                                  # Product, Supplier e CategoryInsights ApplicationService
│   ├── handler/ProductImportedHandler.java       # implementa ImportProductUseCase
│   ├── port/in/reactive/, port/out/reactive/     # port reattive: Uni/Multi, ReactiveTransactions
│   ├── service/reactive/                         # Reactive{Product,Supplier,CategoryInsights}ApplicationService
│   └── handler/reactive/                         # ReactiveProductImportedHandler
├── adapter
│   ├── in/rest
│   │   ├── ProductResource.java                  # GET, GET/{id}, POST, PUT, PATCH, DELETE
│   │   ├── SupplierResource.java                 # stessi verbi
│   │   ├── CategoryInsightsResource.java         # GET /{category}
│   │   ├── request/                              # Create/Replace/Patch/Search…Request
│   │   ├── response/                             # Product/SupplierResponse, PagedResponse, ErrorResponse
│   │   ├── mapper/                               # Product/SupplierRestMapper (MapStruct)
│   │   ├── exception/RestExceptionMappers.java   # 404 / 409 / 400 / 503 (anche per i Uni falliti)
│   │   └── reactive/                             # Reactive{Product,Supplier,CategoryInsights}Resource (/api/v1/reactive)
│   ├── in/health/                                # liveness e startup check
│   ├── in/messaging/kafka
│   │   ├── ProductImportedConsumer.java          # @Incoming: valida, mappa, chiama ImportProductUseCase
│   │   ├── message/                              # ProductImportedMessage (contratto) + deserializer JSON
│   │   ├── mapper/ProductMessageMapper.java      # messaggio -> ImportProductCommand
│   │   └── reactive/ReactiveProductImportedConsumer.java # @Incoming con Uni<Void>, topic dedicato
│   ├── out/messaging/kafka
│   │   ├── KafkaProductEventPublisher.java       # implementa ProductEventPublisher, invio dopo il commit
│   │   ├── message/ProductCreatedMessage.java    # contratto in uscita
│   │   ├── mapper/ProductCreatedMessageMapper.java
│   │   └── reactive/ReactiveKafkaProductEventPublisher.java # MutinyEmitter, topic dedicato
│   └── out/persistence
│       ├── jpa                                   # PostgreSQL
│       │   ├── ProductPersistenceAdapter.java    # implementa ProductRepository
│       │   ├── CategoryStatisticsPersistenceAdapter.java # implementa CategoryStatisticsReader (HQL aggregata)
│       │   ├── ProductQueries.java, CategoryStatisticsQuery.java # HQL condivisa da bloccante e reattivo
│       │   ├── reactive/                         # Hibernate Reactive: ReactiveProduct/ReactiveCategoryStatistics
│       │   │                                     #   PersistenceAdapter, PanacheReactiveTransactions, repository/
│       │   ├── entity/ProductEntity.java         # unica entity, usata da ORM e da Reactive
│       │   ├── repository/ProductPanacheRepository.java
│       │   └── mapper/ProductEntityMapper.java   # ProductEntity <-> Product
│       └── mongo                                 # MongoDB
│           ├── SupplierPersistenceAdapter.java   # implementa SupplierRepository
│           ├── SupplierIndexInitializer.java     # indici (unique su code) creati all'avvio
│           ├── SupplierQueries.java              # filtri/ordinamenti BSON condivisi da bloccante e reattivo
│           ├── reactive/                         # ReactiveSupplierPersistenceAdapter, repository/ reattivo
│           ├── document/SupplierDocument.java    # documento della collection "supplier"
│           ├── repository/SupplierPanacheRepository.java
│           └── mapper/SupplierDocumentMapper.java # SupplierDocument <-> Supplier, ObjectId <-> String
├── domain/shared, domain/reservation             # DDD: AggregateRoot, aggregati, eventi, policy, repository
├── application/cqs, application/reservation      # DDD: contratti dei bus; command, query, view, handler
├── adapter/out/bus/cdi                           # DDD: command/query bus sugli eventi CDI asincroni
├── adapter/**/reservation                        # DDD: REST, JPA e Kafka della sezione
└── config                                        # OpenAPI definition, Clock producer, ExecutorProducer
```

## Differenze tra i due adapter di persistenza

Restano tutte dentro l'adapter di uscita; port e service non le vedono.

| Aspetto              | JPA / PostgreSQL                                   | MongoDB                                                    |
|----------------------|----------------------------------------------------|------------------------------------------------------------|
| Identificativo       | `Long` da IDENTITY                                 | `ObjectId`, esposto al core come `String` opaca            |
| Id malformato        | `@Positive` sul path param → 400                    | non può esistere → 404 (l'adapter non interroga lo store)  |
| Schema e indici      | migrazioni Flyway                                  | `SupplierIndexInitializer` all'avvio (`createIndex` idempotente) |
| Query di ricerca     | HQL con parametri nominati                         | filtro BSON (`Filters`), regex con `Pattern.quote`         |
| Update               | entity managed, dirty checking al commit           | documento riletto, copiato e riscritto con `update`        |
| Transazioni          | `@Transactional` nel service                       | nessuna: ogni caso d'uso scrive un solo documento (atomico) |
| Unicità              | vincolo `UNIQUE` + controllo nel service           | indice unique + controllo nel service; `E11000` tradotto in `DuplicateSupplierCodeException` |
| Liste                | —                                                  | `categories` è un array nel documento; il filtro `category` cerca tra gli elementi |

## Mapper e boilerplate

- **MapStruct**: i mapper sono interfacce `@Mapper`; l'implementazione è generata a compile-time
  (`target/generated-sources/annotations`) come bean CDI `@ApplicationScoped`
  (`-Amapstruct.defaultComponentModel=jakarta-cdi` nel `maven-compiler-plugin`) e viene iniettata via costruttore.
  `unmappedTargetPolicy=ERROR`: un campo di destinazione non mappato fa fallire la build.
  Negli unit test si ottengono con `Mappers.getMapper(XxxMapper.class)`.
- **Lombok**: solo dipendenza `provided`, quindi nessuna dipendenza a runtime. `@Getter`/`@Setter` su modelli, entity,
  documenti e request; `@RequiredArgsConstructor` per la constructor injection. Niente `@Data` su entity e documenti;
  `equals`/`hashCode` dei modelli scritti a mano (identità per id).
- L'ordine degli annotation processor (Lombok → MapStruct → `lombok-mapstruct-binding`) è configurato nel `pom.xml`.

## Flusso di una richiesta

```
HTTP ──► ProductResource ──(Request DTO)──► ProductRestMapper ──(Command/Query)──►
     ProductUseCase / ProductApplicationService ──► ProductRepository (port)
     ──► ProductPersistenceAdapter ──► Hibernate ORM Panache ──► PostgreSQL

HTTP ──► SupplierResource ──(Request DTO)──► SupplierRestMapper ──(Command/Query)──►
     SupplierUseCase / SupplierApplicationService ──► SupplierRepository (port)
     ──► SupplierPersistenceAdapter ──► MongoDB Panache ──► MongoDB

Risalita: Entity/Document ──► Entity/DocumentMapper ──► modello ──► application service
     ──► Result ──► RestMapper ──► Response ──► HTTP
```

## Messaggistica Kafka

Livello 1, quindi **niente domain event**: l'application service (o l'handler) chiama direttamente la port
`ProductEventPublisher` dopo il salvataggio. Il core non sa nulla di Kafka: topic, formato JSON e chiavi sono
confinati negli adapter `adapter/in/messaging/kafka` e `adapter/out/messaging/kafka`.

```
Kafka pim.product-imported.v1 ──► ProductImportedConsumer ──(validazione, ProductMessageMapper)──►
     ImportProductCommand ──► ImportProductUseCase / ProductImportedHandler ──► ProductRepository (port)
     ──► PostgreSQL
                                                        └──► ProductEventPublisher (port)

POST /api/v1/products ──► ProductApplicationService.create ──► ProductRepository ──► ProductEventPublisher (port)

ProductEventPublisher ──► KafkaProductEventPublisher ──(dopo il commit)──► Kafka catalog.product-created.v1
```

| Canale             | Topic                          | Direzione | Chiave | Valore                                   |
|--------------------|--------------------------------|-----------|--------|------------------------------------------|
| `product-imported` | `pim.product-imported.v1`      | ingresso  | SKU    | `ProductImportedMessage` (JSON)          |
| —                  | `pim.product-imported.v1.dlq`  | uscita    | SKU    | messaggi scartati + header `dead-letter-*` |
| `product-created`  | `catalog.product-created.v1`   | uscita    | SKU    | `ProductCreatedMessage` (JSON)           |

Formato (busta comune: `eventId`, `eventType`, `occurredAt`, `data`):

```json
{ "eventId": "6f1c2a4e-…", "eventType": "ProductImported", "occurredAt": "2026-12-19T10:00:00Z",
  "data": { "sku": "SKU-1", "name": "Mouse", "description": "…", "category": "peripherals",
            "price": 19.90, "stock": 10, "active": true } }
```

`ProductCreated` ha la stessa busta; `data` contiene `id, sku, name, description, category, price, stock, active, createdAt`.

Garanzie e limiti:

- **Idempotenza del consumer**: Kafka consegna almeno una volta. Se lo SKU esiste già l'handler scarta l'evento senza
  errore, quindi una riconsegna non crea duplicati e non manda il messaggio in DLQ.
- **Messaggi non validi**: stessi vincoli di `CreateProductRequest`. JSON malformato, vincoli violati o eccezioni
  dell'handler provocano il nack e il messaggio va sul topic DLQ; il consumo prosegue. Un `eventType` diverso da
  `ProductImported` viene ignorato (log).
- **Invio dopo il commit**: `KafkaProductEventPublisher` registra una `Synchronization` JTA e invia solo con esito
  COMMITTED; un rollback non emette nulla. Senza transazione attiva invia subito.
- **Nessun outbox**: se il broker non è raggiungibile dopo il commit l'evento si perde (resta il log d'errore).
  Per una garanzia at-least-once il passo successivo è il transactional outbox.
- **Ordinamento**: chiave = SKU, quindi gli eventi dello stesso prodotto stanno nella stessa partizione.
- Anche i prodotti creati dal consumer pubblicano `ProductCreated`: per gli altri servizi una creazione è una creazione,
  qualunque sia l'origine.

## DDD + CQS: prenotazioni e giacenze

Due aggregati: `StockReservation` (un cliente prenota una quantità di uno SKU) e `StockItem` (giacenza fisica e
quantità impegnata). Ogni command modifica direttamente un solo aggregato; il secondo reagisce al domain event.

```
POST /api/v1/ddd/reservations ─► StockReservationResource ─► CommandBus                    ┐
  ─ fireAsync(PlaceReservationCommand) ─► ReservationCommandHandler                        │
        StockReservation.place ─► ReservationPolicy (domain service)                       │ una sola
        StockReservationRepository.save ─► domain event ReservationPlaced                  │ transazione
  ─ fireAsync(ReservationPlaced) ─► ReservationDomainEventHandler                          │ JTA
        StockItem.allocate ─► StockItemRepository.save ─► ReservationIntegrationEventPublisher
  ─ commit                                                                                 ┘
  ─ dopo il commit: Kafka catalog.stock-reservation.v1; GetReservationQuery ─► risposta 201
```

| Elemento | Dove | Ruolo |
|---|---|---|
| Aggregati | `domain/reservation` | stato privato, nessun setter, invarianti nei metodi (`0 ≤ allocated ≤ onHand`) |
| `ReservationPolicy` | `domain/reservation` | domain service: un cliente prenota al massimo il 50% della giacenza fisica di uno SKU. Servono `StockItem` e la somma delle *altre* prenotazioni, quindi l'aggregato in memoria non basta |
| Command e query | `application/reservation` | un command restituisce al più un id; la risposta HTTP viene da una query successiva |
| Handler | `application/reservation/handler` | l'application service: metodi `@ObservesAsync`, uno per messaggio |
| Bus | `adapter/out/bus/cdi` | `Event.fireAsync`; la risposta viaggia nel messaggio, perché un evento CDI non restituisce valori |

**Eventi asincroni nella stessa transazione.** Di norma un observer `@ObservesAsync` gira su un altro thread senza la
transazione del chiamante. Qui la condivide per due motivi:

- `fireAsync` usa il `ManagedExecutor` di Quarkus, che propaga la transazione JTA al thread dell'observer;
- `CdiCommandBus.dispatch` è `@Transactional` e restituisce un `CompletionStage`: Quarkus fa commit o rollback solo
  quando lo stage si completa.

Command ed eventi sono consegnati in sequenza, mai in parallelo, perché condividono la sessione Hibernate, che non è
thread-safe. Il repository passa gli eventi dell'aggregato a una coda `@TransactionScoped`, che il bus svuota prima
del commit.

Garanzie e limiti:

- **Tutto o niente**: se `StockItem` non ha merce sufficiente, l'eccezione nel secondo handler annulla anche la
  prenotazione e nessun messaggio parte.
- **Concorrenza**: la policy legge prima `StockItem`, poi la somma. Se un'altra richiesta conferma nel frattempo, il
  lock ottimistico (`@Version`) fa fallire il salvataggio: 409 `CONCURRENT_UPDATE`, il client può riprovare.
- **Prezzo della transazione unica**: le prenotazioni dello stesso SKU competono sulla stessa riga. Con molta
  concorrenza conviene la consistenza eventuale tra i due aggregati.
- **Kafka senza outbox**: l'invio avviene dopo il commit; se il broker è giù in quel momento, l'evento si perde.
- **Bus in memoria**: nessun retry e nessuna persistenza dei messaggi.
- **Solo versione bloccante**: l'esempio si basa su JTA e JDBC. Il resource è `@Blocking` perché una transazione JTA non
  può iniziare sull'event loop.

Integration event (chiave = id prenotazione), con `eventType` `StockReservationConfirmed`, `StockReservationChanged` o
`StockReservationCancelled`. Una modifica della sola nota non genera eventi. In `StockReservationCancelled`, `quantity` è
la quantità liberata.

```json
{ "eventId": "…", "eventType": "StockReservationConfirmed", "occurredAt": "2026-12-19T10:00:00Z",
  "data": { "reservationId": "…", "sku": "SKU-1", "customerCode": "CUST-1", "quantity": 10, "available": 90 } }
```

La quota si configura con `catalog.reservations.max-customer-share` (default `0.5`).

## Concorrenza: Category insights

`GET /api/v1/category-insights/{category}?simulations=1000000` restituisce statistiche dei prodotti della categoria
e una stima simulata della domanda giornaliera. Le due parti sono indipendenti, quindi si calcolano in parallelo:

```
                         ┌─► db-executor  ─► CategoryStatisticsReader ─► PostgreSQL     (I/O bound)  ─┐
CategoryInsightsResource ┤                                                                           ├─► thenCombine ─► result
  ─► ApplicationService  └─► cpu-executor ─► MonteCarloDemandSimulator                  (CPU bound)  ─┘   (orTimeout)
```

`CategoryInsightsApplicationService` avvia i due task con `CompletableFuture.supplyAsync`, li combina con `thenCombine`
e attende con `orTimeout(...).join()`. La risposta include i tempi (`statisticsMillis`, `simulationMillis`,
`totalMillis`): in parallelo il totale è vicino al più lento dei due, in sequenza sarebbe la somma.

Scelte:

- **Due executor, iniettati come `java.util.concurrent.Executor`** (`config/ExecutorProducer`): il service non conosce
  Quarkus e negli unit test riceve executor del JDK.
  - `db-executor`: il `ManagedExecutor` di Quarkus (worker pool gestito, propagazione del contesto).
  - `cpu-executor`: pool fisso di platform thread, uno per core (`cpu-worker-N`). Un calcolo lungo non sottrae thread
    alle richieste HTTP né alle query. I virtual thread non servono per il CPU bound: non si sospendono mai su I/O.
- **Transazione per task**: il service non è `@Transactional`. Il `ManagedExecutor` propagherebbe la transazione JTA
  al task, ma qui serve solo alla query, non al calcolo; l'adapter di persistenza è `@Transactional` e apre una transazione breve (con la sua sessione
  Hibernate) sul thread del `db-executor`.
- **Errori**: l'eccezione di un task arriva al chiamante così com'è (es. errore del database → 500); oltre
  `catalog.insights.timeout` (default `10s`) si ottiene `InsightsTimeoutException` → **503 `INSIGHTS_TIMEOUT`**.
- **Simulazione**: Monte Carlo con seed derivato dalla categoria (deterministica), Box-Muller, domanda lognormale con
  stagionalità settimanale, media e deviazione standard con Welford (memoria costante). `simulations` tra 1.000 e
  10.000.000 regola il carico CPU.
- **Limite di `CompletableFuture`**: se un task fallisce o scade il timeout, l'altro viene cancellato, ma `cancel` non
  interrompe il calcolo già in corso, che termina a vuoto. La structured concurrency (`StructuredTaskScope`) gestirebbe
  fork, join e cancellazione come un'unica unità, ma in JDK 25 è ancora una preview (`--enable-preview`).

## Stack reattivo

Stessi scenari, stesse regole, stesse risposte HTTP: cambia il modello di esecuzione.

| Aspetto                 | Bloccante (`/api/v1/...`)                          | Reattivo (`/api/v1/reactive/...`)                          |
|-------------------------|----------------------------------------------------|------------------------------------------------------------|
| Thread                  | worker thread, uno per richiesta, bloccato sull'I/O | event loop: non si blocca mai, l'I/O libera il thread       |
| Tipi di ritorno         | valori                                             | `Uni<T>` (0..1 valore o fallimento), `Multi<T>` (flusso)    |
| PostgreSQL              | Hibernate ORM Panache su JDBC                      | Hibernate Reactive Panache su vertx-pg-client               |
| MongoDB                 | MongoDB Panache                                    | `ReactivePanacheMongoRepository`                           |
| Transazione             | `@Transactional` (JTA, legata al thread)            | port `ReactiveTransactions` → `Panache.withTransaction`     |
| Sessione per le letture | implicita                                          | `@WithSession` sull'adapter                                |
| Evento dopo il commit   | `Synchronization` JTA nel publisher                | `.call(publisher::publishCreated)` dopo il Uni della transazione |
| Kafka consumer          | `void` + `@Blocking`                               | `Uni<Void>`, senza `@Blocking`                             |
| Kafka producer          | `Emitter` (fire and forget)                        | `MutinyEmitter`, il Uni si completa all'ack del broker     |
| Parallelo (insights)    | `CompletableFuture` + 2 executor + `join()`         | `Uni.combine()`; solo la CPU su `runSubscriptionOn(cpu-executor)` |
| Stream                  | —                                                  | `GET .../stream` in NDJSON (`Multi`)                       |

Punti da sapere:

- **Lazy**: un `Uni` non fa nulla finché qualcuno non si sottoscrive. Nei controller lo fa Quarkus quando il metodo
  restituisce il Uni; nei test si usa `await()` o `UniAssertSubscriber`, mai nel codice applicativo.
- **Composizione**: `map` trasforma, `chain` concatena un passo asincrono, `call` esegue un passo asincrono e mantiene
  il valore, `invoke` un effetto sincrono. Un'eccezione lanciata in un passo diventa il fallimento del Uni e arriva
  agli stessi `RestExceptionMappers` dello stack bloccante (404/409/503).
- **Transazione come port**: il service reattivo racchiude le scritture in `ReactiveTransactions.inTransaction(...)`.
  Il Uni restituito si completa solo dopo il commit, quindi ciò che viene concatenato dopo (la pubblicazione su
  Kafka) avviene a transazione confermata, senza callback JTA.
- **Una sessione Hibernate Reactive non ammette operazioni concorrenti**: nella ricerca lista e conteggio sono
  concatenati (`chain`). Con MongoDB reattivo invece partono in parallelo (`Uni.combine()`).
- **Streaming**: MongoDB emette i documenti dal cursore man mano (streaming vero con backpressure). Hibernate Reactive
  non ha cursori: lo stream dei prodotti carica la lista e la emette come `Multi` (API a flusso, memoria no).
- **`@Blocking` e `runSubscriptionOn`**: sull'event loop non si può bloccare. Se un endpoint reattivo deve chiamare
  codice bloccante, `@Blocking` sposta *l'intero metodo* su un worker thread. Qui non serve mai: tutto l'I/O è non
  bloccante e l'unico lavoro pesante, la simulazione CPU degli insights, viene spostato *da solo* sul pool CPU con
  `runSubscriptionOn(cpu-executor)`, mentre la query resta sull'event loop. Lo stack bloccante usa invece `@Blocking`
  sul consumer Kafka, perché lì JDBC e JTA bloccano.
- **ORM e Reactive nella stessa app** (Quarkus ≥ 3.24): stessa entity `ProductEntity`, due persistence unit con
  contesti separati. Mai usarli entrambi nello stesso metodo. Flyway resta su JDBC; in prod il driver reattivo si
  configura con `DB_REACTIVE_URL`.
- **Kafka**: topic dedicati (`pim.product-imported.reactive.v1` con DLQ, `catalog.product-created.reactive.v1`), così
  i due consumer non si contendono gli stessi messaggi. Stesso formato, stesse garanzie (idempotenza su SKU, DLQ,
  evento perso se il broker è giù dopo il commit).

## Endpoint

| Metodo | Path                         | Esito                          |
|--------|------------------------------|--------------------------------|
| GET    | /api/v1/products?name=&category=&minPrice=&maxPrice=&active=&page=&size=&sort=&direction= | 200 / 400 |
| GET    | /api/v1/products/{id}        | 200 / 404                      |
| POST   | /api/v1/products             | 201 + Location / 400 / 409     |
| PUT    | /api/v1/products/{id}        | 200 / 400 / 404 / 409          |
| PATCH  | /api/v1/products/{id}        | 200 / 400 / 404 / 409          |
| DELETE | /api/v1/products/{id}        | 204 / 404                      |
| GET    | /api/v1/suppliers?name=&country=&category=&active=&page=&size=&sort=&direction= | 200 / 400 |
| GET    | /api/v1/suppliers/{id}       | 200 / 404                      |
| POST   | /api/v1/suppliers            | 201 + Location / 400 / 409     |
| PUT    | /api/v1/suppliers/{id}       | 200 / 400 / 404 / 409          |
| PATCH  | /api/v1/suppliers/{id}       | 200 / 400 / 404 / 409          |
| DELETE | /api/v1/suppliers/{id}       | 204 / 404                      |
| GET    | /api/v1/category-insights/{category}?simulations= | 200 / 400 / 503 |
| *      | /api/v1/reactive/products, /api/v1/reactive/products/{id} | stessi verbi ed esiti di /api/v1/products |
| GET    | /api/v1/reactive/products/stream?…  (NDJSON)  | 200 / 400 (filtri e ordinamento, senza paginazione) |
| *      | /api/v1/reactive/suppliers, /api/v1/reactive/suppliers/{id} | stessi verbi ed esiti di /api/v1/suppliers |
| GET    | /api/v1/reactive/suppliers/stream?… (NDJSON)  | 200 / 400                      |
| GET    | /api/v1/reactive/category-insights/{category}?simulations= | 200 / 400 / 503 |
| GET    | /api/v1/ddd/reservations?sku=&customerCode=&page=&size=&sort=&direction= | 200 / 400 |
| GET    | /api/v1/ddd/reservations/{id} | 200 / 404                     |
| POST   | /api/v1/ddd/reservations     | 201 + Location / 400 / 404 / 409 / 422 |
| PUT, PATCH | /api/v1/ddd/reservations/{id} | 200 / 400 / 404 / 409 / 422 |
| DELETE | /api/v1/ddd/reservations/{id} | 204 / 404 / 409               |
| GET    | /api/v1/ddd/stock-items?sku=&page=&size= | 200 / 400          |
| POST   | /api/v1/ddd/stock-items      | 201 / 400 / 409                |
| PATCH  | /api/v1/ddd/stock-items/{sku} | 200 / 400 / 404 / 409 / 422   |
| GET    | /q/health, /q/health/live, /q/health/ready, /q/health/started | |
| GET    | /q/openapi, /q/swagger-ui    |                                |

Fornitori: `country` è un codice ISO a 2 lettere (salvato maiuscolo); email e categorie sono salvate minuscole,
categorie senza duplicati. In PATCH `categories`, se presente, sostituisce l'intero elenco.

## Comandi

Prerequisiti: JDK 25, Maven 3.9+, Docker o Podman (per Dev Services, test del repository ed e2e).
Tutti i comandi vanno eseguiti dalla cartella `src/backend`.

```bash
mvn quarkus:dev                 # avvia con PostgreSQL, MongoDB e Kafka in Dev Services; Swagger UI su http://localhost:8080/q/swagger-ui
docker compose -f ../../docker-compose.dev-runtime.yml up -d && mvn quarkus:dev -Dquarkus.profile=dev-runtime   # dev con le dipendenze del compose
mvn test -Punit                 # solo unit test (JUnit/Mockito, nessun Docker)
mvn test -Dgroups=database      # solo test dei repository (PostgreSQL e MongoDB via Dev Services)
mvn test                        # tutto: unit + repository + e2e (database in container)
mvn package -DskipTests && docker compose -f ../../docker-compose.dev-runtime.yml up -d && java -jar target/quarkus-app/quarkus-run.jar
docker build -t catalog-backend .   # immagine JVM (Dockerfile multi-stage); stack completo: docker compose up dalla root
```

In profilo prod il datasource si configura con `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (e `DB_REACTIVE_URL` per lo stack
reattivo, es. `postgresql://localhost:5432/catalog`); MongoDB con `MONGO_URL`;
Kafka con `KAFKA_BOOTSTRAP_SERVERS`. In dev si può pubblicare un messaggio di prova sul topic in ingresso dalla Dev UI
(`http://localhost:8080/q/dev-ui`, sezione Kafka).

Per sviluppare contro dipendenze persistenti (dati che sopravvivono ai riavvii di Quarkus, Kafka consultabile da Redpanda Console) si avvia
`docker-compose.dev-runtime.yml` (nella root del repository) e si lancia `mvn quarkus:dev -Dquarkus.profile=dev-runtime`: il profilo eredita da `dev`, disattiva i
Dev Services e si collega alle porte pubblicate dal compose (5432, 27017, 9092), sovrascrivibili con le stesse
variabili d'ambiente del profilo prod.

Con `docker compose -f ../../docker-compose.dev-runtime.yml up -d` parte anche Redpanda Console, una UI per consultare topic, messaggi e consumer group di Kafka,
su `http://localhost:8081`.

## Test

Ogni livello di test esiste per entrambe le risorse.

| Livello                  | Product (PostgreSQL)                         | Supplier (MongoDB)                            |
|--------------------------|----------------------------------------------|-----------------------------------------------|
| Application service      | `ProductApplicationServiceTest` + `InMemoryProductRepository` | `SupplierApplicationServiceTest` + `InMemorySupplierRepository` |
| Mapper REST              | `ProductRestMapperTest`                      | `SupplierRestMapperTest`                      |
| Mapper persistenza       | `jpa/mapper/ProductEntityMapperTest`         | `mongo/mapper/SupplierDocumentMapperTest`     |
| Adapter, unit (Mockito)  | `jpa/ProductPersistenceAdapterUnitTest`      | `mongo/SupplierPersistenceAdapterUnitTest`    |
| Adapter, integrazione    | `jpa/ProductPersistenceAdapterTest`          | `mongo/SupplierPersistenceAdapterTest`        |
| E2E HTTP                 | `e2e/ProductResourceE2ETest`                 | `e2e/SupplierResourceE2ETest`                 |

Stack reattivo (stessa piramide; i fake reattivi delegano a quelli in memoria e restituiscono Uni/Multi):

| Livello                  | Test                                                                 |
|--------------------------|----------------------------------------------------------------------|
| Application service      | `service/reactive/Reactive{Product,Supplier}ApplicationServiceTest` (stessi casi dei bloccanti, più laziness, ordine commit → publish, rollback senza evento, stream), `ReactiveCategoryInsightsApplicationServiceTest` (parallelismo, simulazione sul pool CPU, errori, timeout) |
| Handler                  | `handler/reactive/ReactiveProductImportedHandlerTest`                |
| Query condivise          | `jpa/ProductQueriesTest`, `mongo/SupplierQueriesTest`                |
| Adapter, unit (Mockito)  | `Reactive{Product,Supplier}PersistenceAdapterUnitTest`, `ReactiveProductImportedConsumerUnitTest`, `ReactiveKafkaProductEventPublisherUnitTest` |
| Adapter, integrazione    | `jpa/reactive/Reactive{Product,CategoryStatistics}PersistenceAdapterTest` (`@RunOnVertxContext` + `TransactionalUniAsserter`), `mongo/reactive/ReactiveSupplierPersistenceAdapterTest` |
| E2E                      | `Reactive{Product,Supplier}ResourceE2ETest` (gli stessi test dei bloccanti con `BASE` reattivo, più stream NDJSON e lettura incrociata tra i due stack), `ReactiveProductKafkaE2ETest`, `ReactiveCategoryInsightsResourceE2ETest` |

Category insights:

| Livello                  | Test                                                                 |
|--------------------------|----------------------------------------------------------------------|
| Application service      | `CategoryInsightsApplicationServiceTest`: aggregazione, parallelismo (i due task si aspettano su un `CountDownLatch`: in sequenza il test fallirebbe), tempo totale ≈ task più lento, propagazione degli errori, timeout |
| Simulazione              | `simulation/MonteCarloDemandSimulatorTest`: determinismo, range dei valori |
| Mapper REST              | `CategoryInsightsRestMapperTest`                                     |
| Adapter, unit (Mockito)  | `jpa/CategoryStatisticsPersistenceAdapterUnitTest`: HQL, parametro, conversione degli aggregati |
| Adapter, integrazione    | `jpa/CategoryStatisticsPersistenceAdapterTest` (PostgreSQL reale)    |
| E2E HTTP                 | `e2e/CategoryInsightsResourceE2ETest`                                |

DDD + CQS:

| Livello                  | Test                                                                 |
|--------------------------|----------------------------------------------------------------------|
| Dominio                  | `domain/reservation/StockItemTest`, `StockReservationTest` (con `ReservationPolicy`) |
| Handler                  | `application/reservation/ReservationHandlersTest` (senza bus, fake in memoria) |
| Bus                      | `adapter/out/bus/cdi/CdiCommandBusTest`: thread diversi, stessa transazione, un solo commit, rollback |
| Adapter, unit            | `KafkaReservationIntegrationEventPublisherUnitTest`, `ReservationRestMapperTest` |
| E2E                      | `ReservationResourceE2ETest` (CRUD, regole, rollback dei due aggregati, richieste concorrenti), `ReservationKafkaE2ETest` |

Messaggistica (solo Product):

| Livello                  | Test                                                                 |
|--------------------------|----------------------------------------------------------------------|
| Handler                  | `application/handler/ProductImportedHandlerTest` (fake in memoria + `RecordingProductEventPublisher`) |
| Application service      | `ProductApplicationServiceTest`: pubblica solo alla creazione riuscita |
| Mapper messaggi          | `ProductMessageMapperTest`, `ProductCreatedMessageMapperTest`        |
| Adapter, unit (Mockito)  | `ProductImportedConsumerUnitTest`, `KafkaProductEventPublisherUnitTest` (invio dopo commit, niente invio su rollback, chiave) |
| E2E                      | `e2e/ProductKafkaE2ETest`: Kafka di Dev Services + `KafkaCompanion`  |

- **Unit**: JUnit puro. Gli application service sono testati con un fake in memoria della port di uscita e un
  `Clock` controllabile (`MutableClock`).
- **Adapter, unit**: JUnit + Mockito, senza Quarkus né database. Repository Panache e query sono mock, il mapper
  MapStruct è quello reale. Verificano la logica dell'adapter (HQL o filtro BSON generati, whitelist e direzione
  dell'ordinamento, paginazione, insert/update, mappatura, per Mongo anche conversione degli id e traduzione
  dell'errore di chiave duplicata). Non verificano che la query funzioni davvero sullo store: per quello ci sono i
  test di integrazione. Non si usa H2 in memoria perché la migrazione Flyway contiene un indice su `LOWER(name)` che
  H2 non supporta e `db-kind` è fissato a build time.
- **Adapter, integrazione**: `@QuarkusTest` contro PostgreSQL 17 e MongoDB 8 avviati da Dev Services (Testcontainers).
  Su PostgreSQL ogni test gira in una `@TestTransaction` annullata a fine test; su MongoDB, che non partecipa alla
  transazione JTA, ogni test marca i propri documenti con una categoria univoca e li cancella in `@AfterEach`.
  Hanno il tag JUnit `database` (esclusi da `-Punit`).
- **E2E** (`e2e/`): `@QuarkusTest` + RestAssured su HTTP reale con i database veri. Coprono tutti i verbi,
  i filtri in querystring, la paginazione, gli errori 400/404/409, gli health check (readiness di entrambi i
  database e di Kafka) e il documento OpenAPI. `ProductKafkaE2ETest` produce eventi sul topic in ingresso e legge i
  topic in uscita e DLQ: creazione da evento, idempotenza, evento alla POST (e nessun evento sul 409), DLQ per
  messaggi non validi e JSON malformato.
