# Task 2 - API for sports

Task 1 (ETL) plus a REST API built with WebFlux **Router Functions**.

| Endpoint | Behaviour |
|---|---|
| `POST /api/v1/sport/{sportName}` | creates a sport, `201` + body; `409` (ProblemDetail) if the name exists; `400` if blank |
| `GET /api/v1/sport?q=...` | sports whose name contains `q`, case-insensitive; all sports if `q` is absent |

`SportRouter` (routes) -> `SportHandler` (handlers) -> `SportRepository` (`existsByName`, `findByNameContainingIgnoreCase`).
The duplicate check is `existsByName`; a race between two requests is caught by the unique constraint
(`DuplicateKeyException` -> 409). Below: the ETL part from Task 1.

## Try it

```
mvn spring-boot:run
curl -X POST http://localhost:8080/api/v1/sport/Football
curl "http://localhost:8080/api/v1/sport?q=foot"
```

# ETL process (from Task 1)

Reactive ETL: load items from the Rakuten Ichiba Item Search API and store them as sports through a reactive repository.

| Piece | What it is |
|---|---|
| `Sport` / `SportRepository` | data model `{ id: int, name: string }` and `ReactiveCrudRepository` (Spring Data R2DBC, H2 in-memory) |
| `RakutenClient` | `WebClient` call, JSON parsed in the pipeline: `Mono<JsonNode>` -> `Flux<item>` -> `Flux<name>` |
| `EtlService` | extract -> transform -> load, `distinct()` names, skips names already in the DB |
| `EtlSetup` | setup class, runs the ETL on startup (`etl.enabled=true`) |
| `schema.sql` | creates the `sport` table (`name` is unique) |

## Run

The Rakuten API needs an application id (free registration at https://webservice.rakuten.co.jp/):

```
set RAKUTEN_APPLICATION_ID=<your id>
mvn spring-boot:run
```

Without the id the ETL is skipped with a warning. The item name (`itemName`) is used as the sport name; keyword,
page size and endpoint are in `application.yml` (`etl.rakuten.*`).

## Test

```
mvn verify
```

The tests replace the HTTP call with a stub `ExchangeFunction`, so no network or API key is needed.

## Note

The homework text mentions Gradle; this repository uses Maven for every task (see the root README).
