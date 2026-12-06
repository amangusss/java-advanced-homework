# Task 1 - ETL process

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
