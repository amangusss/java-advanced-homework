# Task 2 - Secret providers (items 12-14)

A page with a text form. Submitting it creates a unique unguessable link (256-bit random token) that gives
one-time access to the secret; after it is read the secret is deleted from the database.

- Sender and recipient must be logged in and have the `STANDARD` permission (item 13).
- Opening the link (`GET /secrets/{token}`) only shows a confirmation page; the secret is revealed and deleted by
  `POST /secrets/{token}/reveal`, so link previews/prefetchers cannot burn it. The delete is atomic, so concurrent
  readers get the secret at most once.
- Docker (item 14): `Dockerfile` (multi-stage, non-root) + `docker-compose.yml` (app + PostgreSQL).

Demo users: `alice@example.com / alice123`, `bob@example.com / bob123` (STANDARD), `guest@example.com / guest123` (no permission).

```
docker compose up --build        # http://localhost:8080
mvn verify                       # tests (H2 in memory)
```

Note: secrets are stored in plain text in the DB; encrypting them at rest would be the next hardening step.
