# Module: Reactive Programming

Stack: Spring WebFlux, Spring Data R2DBC (H2 in-memory), Project Reactor. Each task is a full copy of the previous one
plus its additions (same as in `spring-boot`).

| # | Task | Points | Folder |
|---|---|---|---|
| 1 | ETL process: Rakuten API -> reactive repository | 40 | `task-01-etl` |
| 2 | API for sports (Router Functions: create, search) | 40 | `task-02-api` |
| 3 | ETL with backpressure (`request(20)`) | 20 | `task-03-backpressure` |

Requirements: Java 17, Maven. A Rakuten application id is only needed to run the real ETL, tests use a stub.
