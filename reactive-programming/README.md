# Module: Reactive Programming

Stack: Spring WebFlux, Spring Data R2DBC (H2 in-memory), Project Reactor. Each task is a full copy of the previous one
plus its additions (same as in `spring-boot`).

| # | Task | Points | Folder |
|---|---|---|---|
| 1 | ETL process: Wikidata (instead of Rakuten) -> reactive repository | 40 | `task-01-etl` |
| 2 | API for sports (Router Functions: create, search) | 40 | `task-02-api` |
| 3 | ETL with backpressure (`request(20)`) | 20 | `task-03-backpressure` |

Requirements: Java 17, Maven. No API key is needed: the ETL uses the public Wikidata SPARQL endpoint (Rakuten from the homework returned 503); tests use a stub.

## Run all tests

```
./run-all-tests.sh                                    # Git Bash / Linux / macOS, runs the three tasks one after another
./run-all-tests.sh -Djacoco.skip=true -DforkCount=0   # Windows account name with a parenthesis (surefire cannot fork)
./run-all-tests.sh -Dwikidata.live=true               # additionally a smoke test against the real Wikidata (task 3)
```

No manual steps and no network: the end-to-end tests (`SportsEndToEndTest`, tasks 2 and 3) start the whole application
on a random port, run the ETL at startup against a local stub of the Wikidata endpoint (`StubWikidataServer`) and then
check the data through the API (search, create, `409` on duplicates). Task 3 also has `BackpressureLoggingTest`, which
checks the logged sequence `request(20)`, 20 x `onNext`, `request(20)`, ...
