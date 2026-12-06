# Task 1 - Secured MVC application (items 1-11)

| Item | Implementation |
|---|---|
| 1 | Spring Boot MVC project |
| 2 | `GET /info` -> `{"stats":"MVC application"}`, tested in `SecurityApplicationTests` |
| 3 | Spring Security, everything authenticated; email + password form login |
| 4 | Users in PostgreSQL (Flyway `V1`), no embedded DB at runtime (H2 only in tests) |
| 5 | Passwords stored with BCrypt (random salt embedded in the hash) |
| 6 | `GET /about` is public |
| 7-8 | `GET /admin` (`VIEW_ADMIN`), `GET /info` (`VIEW_INFO`); 3 demo users with different permissions |
| 9 | Custom `/login` page (Thymeleaf), `POST /logout`, redirect to `/login?logout` |
| 10 | Brute-force protection (state in PostgreSQL): 3 failed logins block the email for 5 minutes (`app.security.max-failed-attempts`, `app.security.block-duration`) |
| 11 | `GET /admin/blocked-users` (`VIEW_ADMIN`) lists blocked emails and unblock time |

Demo users (created on first start while the table is empty):

| Email | Password | Permissions |
|---|---|---|
| info@example.com | info123 | VIEW_INFO |
| admin@example.com | admin123 | VIEW_ADMIN |
| super@example.com | super123 | VIEW_INFO, VIEW_ADMIN |

## Run

```
docker compose up --build        # app + PostgreSQL, http://localhost:8080
mvn verify                       # tests (H2 in memory)
```

Notes: failed-login counters and blocks are stored in the `login_attempt` table (Flyway `V2`), so they survive restarts and are shared by all instances. A successful login resets the counter. `/info`, `/admin` also accept HTTP Basic for API clients.
