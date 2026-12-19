# catalog-hex-basic — Livello 1: Hexagonal Architecture (no DDD, no CQS)

Quarkus 3.40 LTS · Java 25 · Maven · PostgreSQL · Flyway · MongoDB · OpenAPI · SmallRye Health · MapStruct · Lombok

Due risorse con gli stessi casi d'uso (ricerca paginata, dettaglio, POST, PUT, PATCH, DELETE) e la stessa
struttura esagonale, ma con persistenza diversa:

| Risorsa   | Endpoint            | Driven adapter                              | Store      |
|-----------|---------------------|---------------------------------------------|------------|
| Product   | `/api/v1/products`  | `adapter/out/persistence/jpa` (Hibernate ORM Panache) | PostgreSQL |
| Supplier  | `/api/v1/suppliers` | `adapter/out/persistence/mongo` (MongoDB Panache)     | MongoDB    |

Il confronto mostra il punto dell'architettura esagonale: dominio, port, application service e adapter REST
hanno la stessa forma; la tecnologia di persistenza è confinata nel proprio adapter di uscita.

## Struttura

```
src/main/java/com/example/catalog
├── domain
│   ├── model/Product.java, Supplier.java         # modelli senza comportamento (no DDD)
│   └── exception/                                # ProductNotFound, DuplicateSku, SupplierNotFound, DuplicateSupplierCode
├── application
│   ├── port/in/ProductUseCase.java               # interfacce degli application service (driving port)
│   ├── port/in/SupplierUseCase.java
│   ├── port/out/ProductRepository.java           # interfacce della persistenza (driven port)
│   ├── port/out/SupplierRepository.java
│   ├── port/out/Product|SupplierSearchCriteria.java
│   ├── command/                                  # Create/Replace/Patch/Delete{Product,Supplier}Command
│   ├── query/                                    # Get{Product,Supplier}ByIdQuery, Search{Products,Suppliers}Query
│   ├── dto/ProductResult.java, SupplierResult.java
│   ├── pagination/                               # PageRequest, PageResult, SortDirection (condivisi)
│   ├── mapper/                                   # {Product,Supplier}{Result,Command}Mapper (MapStruct)
│   └── service/                                  # ProductApplicationService, SupplierApplicationService
├── adapter
│   ├── in/rest
│   │   ├── ProductResource.java                  # GET, GET/{id}, POST, PUT, PATCH, DELETE
│   │   ├── SupplierResource.java                 # stessi verbi
│   │   ├── request/                              # Create/Replace/Patch/Search…Request
│   │   ├── response/                             # Product/SupplierResponse, PagedResponse, ErrorResponse
│   │   ├── mapper/                               # Product/SupplierRestMapper (MapStruct)
│   │   └── exception/RestExceptionMappers.java   # 404 / 409 / 400
│   ├── in/health/                                # liveness e startup check
│   └── out/persistence
│       ├── jpa                                   # PostgreSQL
│       │   ├── ProductPersistenceAdapter.java    # implementa ProductRepository
│       │   ├── entity/ProductEntity.java
│       │   ├── repository/ProductPanacheRepository.java
│       │   └── mapper/ProductEntityMapper.java   # ProductEntity <-> Product
│       └── mongo                                 # MongoDB
│           ├── SupplierPersistenceAdapter.java   # implementa SupplierRepository
│           ├── SupplierIndexInitializer.java     # indici (unique su code) creati all'avvio
│           ├── document/SupplierDocument.java    # documento della collection "supplier"
│           ├── repository/SupplierPanacheRepository.java
│           └── mapper/SupplierDocumentMapper.java # SupplierDocument <-> Supplier, ObjectId <-> String
└── config                                        # OpenAPI definition, Clock producer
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
| GET    | /q/health, /q/health/live, /q/health/ready, /q/health/started | |
| GET    | /q/openapi, /q/swagger-ui    |                                |

Fornitori: `country` è un codice ISO a 2 lettere (salvato maiuscolo); email e categorie sono salvate minuscole,
categorie senza duplicati. In PATCH `categories`, se presente, sostituisce l'intero elenco.

## Comandi

Prerequisiti: JDK 25, Maven 3.9+, Docker o Podman (per Dev Services, test del repository ed e2e).

```bash
mvn quarkus:dev                 # avvia con PostgreSQL e MongoDB in Dev Services; Swagger UI su http://localhost:8080/q/swagger-ui
mvn test -Punit                 # solo unit test (JUnit/Mockito, nessun Docker)
mvn test -Dgroups=database      # solo test dei repository (PostgreSQL e MongoDB via Dev Services)
mvn test                        # tutto: unit + repository + e2e (database in container)
mvn package -DskipTests && docker compose up -d && java -jar target/quarkus-app/quarkus-run.jar
```

In profilo prod il datasource si configura con `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`; MongoDB con `MONGO_URL`.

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
  database) e il documento OpenAPI.
