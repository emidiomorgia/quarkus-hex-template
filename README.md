# catalog-hex-basic — Livello 1: Hexagonal Architecture (no DDD, no CQS)

Quarkus 3.40 LTS · Java 25 · Maven · PostgreSQL · Flyway · OpenAPI · SmallRye Health · MapStruct · Lombok

## Struttura

```
src/main/java/com/example/catalog
├── domain
│   ├── model/Product.java                      # modello senza comportamento (no DDD)
│   └── exception/                              # ProductNotFoundException, DuplicateSkuException
├── application
│   ├── port/in/ProductUseCase.java             # interfaccia dell'application service (driving port)
│   ├── port/out/ProductRepository.java         # interfaccia della persistenza (driven port)
│   ├── port/out/ProductSearchCriteria.java
│   ├── command/                                # Create/Replace/Patch/DeleteProductCommand
│   ├── query/                                  # GetProductByIdQuery, SearchProductsQuery
│   ├── dto/ProductResult.java                  # DTO di uscita verso gli adapter
│   ├── pagination/                             # PageRequest, PageResult, SortDirection
│   ├── mapper/ProductResultMapper.java         # Product -> ProductResult (MapStruct)
│   ├── mapper/ProductCommandMapper.java        # Command -> Product (MapStruct)
│   └── service/ProductApplicationService.java  # implementa ProductUseCase
├── adapter
│   ├── in/rest
│   │   ├── ProductResource.java                # GET, GET/{id}, POST, PUT, PATCH, DELETE
│   │   ├── request/                            # Create/Replace/Patch/SearchProductsRequest
│   │   ├── response/                           # ProductResponse, PagedResponse, ErrorResponse
│   │   ├── mapper/ProductRestMapper.java       # request -> command/query, result -> response (MapStruct)
│   │   └── exception/RestExceptionMappers.java # 404 / 409 / 400
│   ├── in/health/                              # liveness e startup check
│   └── out/persistence
│       ├── ProductPersistenceAdapter.java      # implementa ProductRepository
│       ├── entity/ProductEntity.java           # entity JPA
│       ├── repository/ProductPanacheRepository.java
│       └── mapper/ProductEntityMapper.java     # ProductEntity <-> Product (MapStruct)
└── config                                      # OpenAPI definition, Clock producer
```

## Mapper e boilerplate

- **MapStruct**: i mapper sono interfacce `@Mapper`; l'implementazione è generata a compile-time
  (`target/generated-sources/annotations`) come bean CDI `@ApplicationScoped`
  (`-Amapstruct.defaultComponentModel=jakarta-cdi` nel `maven-compiler-plugin`) e viene iniettata via costruttore.
  `unmappedTargetPolicy=ERROR`: un campo di destinazione non mappato fa fallire la build.
  Negli unit test si ottengono con `Mappers.getMapper(XxxMapper.class)`.
- **Lombok**: solo dipendenza `provided`, quindi nessuna dipendenza a runtime. `@Getter`/`@Setter` su modello, entity e
  request; `@RequiredArgsConstructor` per la constructor injection. Niente `@Data` sull'entity JPA
  e `equals`/`hashCode` di `Product` scritti a mano (identità per id).
- L'ordine degli annotation processor (Lombok → MapStruct → `lombok-mapstruct-binding`) è configurato nel `pom.xml`.

## Flusso di una richiesta

```
HTTP ──► ProductResource ──(Request DTO)──► ProductRestMapper ──(Command/Query)──►
     ProductUseCase / ProductApplicationService ──► ProductRepository (port)
     ──► ProductPersistenceAdapter ──► Panache ──► PostgreSQL

PostgreSQL ──► ProductEntity ──► ProductEntityMapper ──► Product ──►
     ProductApplicationService ──► ProductResult ──► ProductRestMapper ──► ProductResponse ──► HTTP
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
| GET    | /q/health, /q/health/live, /q/health/ready, /q/health/started | |
| GET    | /q/openapi, /q/swagger-ui    |                                |

## Comandi

Prerequisiti: JDK 25, Maven 3.9+, Docker o Podman (per Dev Services e test e2e).

```bash
mvn quarkus:dev                 # avvia con PostgreSQL in Dev Services; Swagger UI su http://localhost:8080/q/swagger-ui
mvn test -Punit                 # solo unit test (JUnit/Mockito, nessun Docker)
mvn test -Dgroups=database      # solo test del repository (PostgreSQL via Dev Services)
mvn test                        # tutto: unit + repository + e2e (PostgreSQL in container)
mvn package -DskipTests && docker compose up -d && java -jar target/quarkus-app/quarkus-run.jar
```

In profilo prod il datasource si configura con `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.

## Test

- **Unit** (`application/service`, `adapter/in/rest/mapper`, `adapter/out/persistence/mapper`): JUnit puro.
  L'application service è testato con un fake in memoria della port `ProductRepository` e un `Clock` controllabile.
- **Repository, unit** (`adapter/out/persistence/ProductPersistenceAdapterUnitTest`): JUnit + Mockito, senza Quarkus
  né database. `ProductPanacheRepository` e `PanacheQuery` sono mock, il mapper MapStruct è quello reale. Verificano la
  logica dell'adapter: HQL e parametri generati dai filtri, whitelist e direzione dell'ordinamento, paginazione,
  scelta insert/update, mappatura. Non verificano che l'HQL funzioni davvero su PostgreSQL: per quello c'è il test seguente.
  Non si usa H2 in memoria perché la migrazione Flyway contiene un indice su `LOWER(name)` che H2 non supporta e
  `db-kind` è fissato a build time (servirebbe un secondo build Quarkus solo per i test).
- **Repository, integrazione** (`adapter/out/persistence/ProductPersistenceAdapterTest`): `@QuarkusTest` sull'adapter Panache
  contro PostgreSQL 17 avviato da Dev Services (Testcontainers, serve Docker o Podman), con lo schema delle migrazioni Flyway.
  Verificano insert/update, `created_at` immutabile, vincolo di unicità sullo SKU, filtri, ordinamento e paginazione.
  Ogni test gira in una `@TestTransaction` annullata a fine test. Hanno il tag JUnit `database`: per lanciare solo questi,
  `mvn test -Dgroups=database`.
- **E2E** (`e2e/`): `@QuarkusTest` + RestAssured su HTTP reale con PostgreSQL vero. Coprono tutti i verbi,
  i filtri in querystring, la paginazione, gli errori 400/404/409, gli health check e il documento OpenAPI.
