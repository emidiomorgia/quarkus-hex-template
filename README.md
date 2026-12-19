# catalog-hex-basic — Livello 1: Hexagonal Architecture (no DDD, no CQS)

Quarkus 3.40 LTS · Java 25 · Maven · PostgreSQL · Flyway · MongoDB · Kafka · OpenAPI · SmallRye Health · MapStruct · Lombok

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
│   └── handler/ProductImportedHandler.java       # implementa ImportProductUseCase
├── adapter
│   ├── in/rest
│   │   ├── ProductResource.java                  # GET, GET/{id}, POST, PUT, PATCH, DELETE
│   │   ├── SupplierResource.java                 # stessi verbi
│   │   ├── CategoryInsightsResource.java         # GET /{category}
│   │   ├── request/                              # Create/Replace/Patch/Search…Request
│   │   ├── response/                             # Product/SupplierResponse, PagedResponse, ErrorResponse
│   │   ├── mapper/                               # Product/SupplierRestMapper (MapStruct)
│   │   └── exception/RestExceptionMappers.java   # 404 / 409 / 400
│   ├── in/health/                                # liveness e startup check
│   ├── in/messaging/kafka
│   │   ├── ProductImportedConsumer.java          # @Incoming: valida, mappa, chiama ImportProductUseCase
│   │   ├── message/                              # ProductImportedMessage (contratto) + deserializer JSON
│   │   └── mapper/ProductMessageMapper.java      # messaggio -> ImportProductCommand
│   ├── out/messaging/kafka
│   │   ├── KafkaProductEventPublisher.java       # implementa ProductEventPublisher, invio dopo il commit
│   │   ├── message/ProductCreatedMessage.java    # contratto in uscita
│   │   └── mapper/ProductCreatedMessageMapper.java
│   └── out/persistence
│       ├── jpa                                   # PostgreSQL
│       │   ├── ProductPersistenceAdapter.java    # implementa ProductRepository
│       │   ├── CategoryStatisticsPersistenceAdapter.java # implementa CategoryStatisticsReader (HQL aggregata)
│       │   ├── entity/ProductEntity.java
│       │   ├── repository/ProductPanacheRepository.java
│       │   └── mapper/ProductEntityMapper.java   # ProductEntity <-> Product
│       └── mongo                                 # MongoDB
│           ├── SupplierPersistenceAdapter.java   # implementa SupplierRepository
│           ├── SupplierIndexInitializer.java     # indici (unique su code) creati all'avvio
│           ├── document/SupplierDocument.java    # documento della collection "supplier"
│           ├── repository/SupplierPanacheRepository.java
│           └── mapper/SupplierDocumentMapper.java # SupplierDocument <-> Supplier, ObjectId <-> String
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
- **Transazione per thread**: la transazione JTA è legata al thread e non attraversa gli executor, quindi il service
  non è `@Transactional`; l'adapter di persistenza è `@Transactional` e apre una transazione breve (con la sua sessione
  Hibernate) sul thread del `db-executor`.
- **Errori**: l'eccezione di un task arriva al chiamante così com'è (es. errore del database → 500); oltre
  `catalog.insights.timeout` (default `10s`) si ottiene `InsightsTimeoutException` → **503 `INSIGHTS_TIMEOUT`**.
- **Simulazione**: Monte Carlo con seed derivato dalla categoria (deterministica), Box-Muller, domanda lognormale con
  stagionalità settimanale, media e deviazione standard con Welford (memoria costante). `simulations` tra 1.000 e
  10.000.000 regola il carico CPU.
- **Limite di `CompletableFuture`**: se un task fallisce o scade il timeout, l'altro viene cancellato, ma `cancel` non
  interrompe il calcolo già in corso, che termina a vuoto. La structured concurrency (`StructuredTaskScope`) gestirebbe
  fork, join e cancellazione come un'unica unità, ma in JDK 25 è ancora una preview (`--enable-preview`).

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
| GET    | /q/health, /q/health/live, /q/health/ready, /q/health/started | |
| GET    | /q/openapi, /q/swagger-ui    |                                |

Fornitori: `country` è un codice ISO a 2 lettere (salvato maiuscolo); email e categorie sono salvate minuscole,
categorie senza duplicati. In PATCH `categories`, se presente, sostituisce l'intero elenco.

## Comandi

Prerequisiti: JDK 25, Maven 3.9+, Docker o Podman (per Dev Services, test del repository ed e2e).

```bash
mvn quarkus:dev                 # avvia con PostgreSQL, MongoDB e Kafka in Dev Services; Swagger UI su http://localhost:8080/q/swagger-ui
mvn test -Punit                 # solo unit test (JUnit/Mockito, nessun Docker)
mvn test -Dgroups=database      # solo test dei repository (PostgreSQL e MongoDB via Dev Services)
mvn test                        # tutto: unit + repository + e2e (database in container)
mvn package -DskipTests && docker compose up -d && java -jar target/quarkus-app/quarkus-run.jar
```

In profilo prod il datasource si configura con `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`; MongoDB con `MONGO_URL`;
Kafka con `KAFKA_BOOTSTRAP_SERVERS`. In dev si può pubblicare un messaggio di prova sul topic in ingresso dalla Dev UI
(`http://localhost:8080/q/dev-ui`, sezione Kafka).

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

Category insights:

| Livello                  | Test                                                                 |
|--------------------------|----------------------------------------------------------------------|
| Application service      | `CategoryInsightsApplicationServiceTest`: aggregazione, parallelismo (i due task si aspettano su un `CountDownLatch`: in sequenza il test fallirebbe), tempo totale ≈ task più lento, propagazione degli errori, timeout |
| Simulazione              | `simulation/MonteCarloDemandSimulatorTest`: determinismo, range dei valori |
| Mapper REST              | `CategoryInsightsRestMapperTest`                                     |
| Adapter, unit (Mockito)  | `jpa/CategoryStatisticsPersistenceAdapterUnitTest`: HQL, parametro, conversione degli aggregati |
| Adapter, integrazione    | `jpa/CategoryStatisticsPersistenceAdapterTest` (PostgreSQL reale)    |
| E2E HTTP                 | `e2e/CategoryInsightsResourceE2ETest`                                |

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
