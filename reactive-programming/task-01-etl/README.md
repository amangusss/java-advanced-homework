# Task 1 - ETL process

Reactive ETL: load sports from the public Wikidata SPARQL endpoint and store them through a reactive repository.

| Piece | What it is |
|---|---|
| `Sport` / `SportRepository` | data model `{ id: int, name: string }` and `ReactiveCrudRepository` (Spring Data R2DBC, H2 in-memory) |
| `WikidataClient` | `WebClient` call, JSON parsed in the pipeline: `Mono<JsonNode>` -> `Flux<binding>` -> `Flux<name>` |
| `EtlService` | extract -> transform -> load, `distinct()` names, skips names already in the DB |
| `EtlSetup` | setup class, runs the ETL on startup (`etl.enabled=true`) |
| `schema.sql` | creates the `sport` table (`name` is unique) |

## Run

```
mvn spring-boot:run
```

The ETL runs on startup against `https://query.wikidata.org/sparql` (no key needed, 100 sports of type "type of sport",
English labels; entities without an English label are skipped). The query and endpoint are in `application.yml`
(`etl.wikidata.*`).

Rakuten Ichiba (named in the homework) was replaced because its API answered `503 Service Temporarily Unavailable`
and needs a registration; the data model, repository and pipeline are the same.

## Test

```
mvn verify
```

The tests replace the HTTP call with a stub `ExchangeFunction`, so no network is needed.

## Note

The homework text mentions Gradle; this repository uses Maven for every task (see the root README).
