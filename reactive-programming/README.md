# Module: Reactive Programming

Stack: Spring WebFlux, Spring Data R2DBC (H2 in-memory), Project Reactor. Each task is a full copy of the previous one
plus its additions (same as in `spring-boot`).

| # | Task | Points | Folder |
|---|---|---|---|
| 1 | ETL process: Wikidata (instead of Rakuten) -> reactive repository | 40 | `task-01-etl` |
| 2 | API for sports (Router Functions: create, search) | 40 | `task-02-api` |
| 3 | ETL with backpressure (`request(20)`) | 20 | `task-03-backpressure` |

Requirements: Java 17, Maven. No API key is needed: the ETL uses the public Wikidata SPARQL endpoint (Rakuten from the homework returned 503); tests use a stub.
