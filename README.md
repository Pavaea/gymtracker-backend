# GymTracker Backend

REST API for logging strength training, built with Spring Boot. It stores
workouts, sets and rest times, and computes the numbers a powerlifter
actually looks at: estimated one-rep max (e1RM), personal records and weekly
volume per muscle.

- Frontend: [gymtracker-frontend](https://github.com/Pavaea/gymtracker-frontend#readme) (React, TypeScript, Tailwind)
- Live app: https://pavaea.github.io/gymtracker-frontend/
- Live API: https://gymtracker-backend-zurk.onrender.com (free tier, the first
  request after a while can take up to a minute while the server starts).
  Register an account or start a temporary demo account to try it.

## Why

I train powerlifting and wanted a log that shows e1RM trends and weekly sets
per muscle without a subscription. It is also my portfolio project for
backend work: a small but complete Spring Boot service with authentication,
migrations, tests and CI.

## Features

- Sign up and log in with JWT authentication
- Log workouts: exercises, sets with weight, reps, RIR and a warm-up flag
- Library of 76 exercises with equipment, movement pattern and primary and
  secondary muscles, seeded from [free-exercise-db](https://github.com/yuhonas/free-exercise-db)
  (public domain)
- Stats: best e1RM and heaviest set per exercise, e1RM history, weekly volume
  and hard sets per muscle
- Sets that beat the previous best e1RM are marked as personal records
- Rest time per exercise, stored per user; every set records when it was
  logged, so the actual rest between sets is visible
- Temporary demo accounts for visitors: each one gets its own six weeks of
  sample training and is deleted after two hours
- Admin endpoints to list and delete users

## Tech stack

Java 21, Spring Boot 3.5 (Web, Security, Data JPA, Validation), PostgreSQL 16,
Flyway, springdoc-openapi, auth0 java-jwt, Gradle, JUnit 5, Mockito, Testcontainers, Spotless,
Docker, GitHub Actions.

## Architecture

```mermaid
flowchart LR
  user([Browser]) --> spa["React SPA<br/>GitHub Pages"]
  spa -- "REST, JWT as Bearer token" --> api["Spring Boot API<br/>Render"]
  api -- "JPA" --> db[("PostgreSQL<br/>Neon")]
  flyway["Flyway migrations<br/>at startup"] -.-> db
```

Inside the API:

```
web (controllers, DTO records)  ->  service  ->  domain (entities, repositories)  ->  PostgreSQL
```

- **Controllers** only map HTTP to service calls and return DTO records. No
  entity is serialized directly, so internal fields such as password hashes
  never leave the server.
- **Services** hold the rules: one open workout per user, closed workouts are
  read-only, other users' data returns 404. Errors are `ResponseStatusException`
  with the matching status code.
- **Authentication** is stateless. `POST /login` or `POST /register` returns a
  JWT (HS256, valid for one hour) that holds the username and role. A filter
  verifies it on every request; there is no server-side session.
- **Schema** is managed by Flyway migrations, and Hibernate only validates it
  (`ddl-auto=validate`).
- **Stats** are computed in plain Java from the user's sessions. e1RM uses the
  Epley formula with reps plus reps in reserve, skips warm-ups and sets above
  10 effective reps, and rounds to 0.5 kg. For weekly sets a primary muscle
  counts 1, a secondary muscle 0.5.

Logging a set and flagging a PR:

```mermaid
sequenceDiagram
  participant UI as React SPA
  participant C as WorkoutSessionController
  participant WS as WorkoutSessionService
  participant St as StatsService
  participant DB as PostgreSQL

  UI->>C: POST /api/sessions/{id}/exercises/{peId}/sets
  C->>WS: addSet(weight, reps, rir, warmup)
  WS->>DB: save set
  WS-->>C: session
  C->>St: getPersonalRecordSetIds(user)
  St->>DB: load sessions, oldest first
  Note over St: skip warm-up sets<br/>e1RM = weight × (1 + (reps + RIR) / 30)<br/>a single rep to failure counts as its weight<br/>no estimate above 10 effective reps<br/>PR if it beats every earlier set of the exercise<br/>never in the first session with that exercise
  St-->>C: PR set ids
  C-->>UI: 201, session with personalRecord per set
```

## Running it

### With Docker Compose (whole app)

Requires Docker. This starts PostgreSQL, the API and the frontend:

```bash
git clone https://github.com/Pavaea/gymtracker-backend.git
cd gymtracker-backend
docker compose up --build
```

- Frontend: http://localhost:5173
- API: http://localhost:8080

A demo account with six weeks of training history is created on start:
**demo** / **demo1234**. You can also register a new account. The compose
file uses local-only credentials; set `JWT_SECRET` in your environment to
override the default secret.

### Locally with Gradle

Requires JDK 21 and a running PostgreSQL. Set the environment variables and
start the app:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/gymtracker
export DB_USERNAME=gymtracker
export DB_PASSWORD=gymtracker
export JWT_SECRET=some-long-random-string
export APP_DEMO_ENABLED=true   # optional
./gradlew bootRun
```

| Variable | Required | Purpose |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | yes | PostgreSQL connection |
| `JWT_SECRET` | yes | Key for signing tokens |
| `PORT` | no | HTTP port, default 8080 |
| `APP_DEMO_ENABLED` | no | Create the demo account with sample workouts |
| `APP_SEED_ENABLED`, `ADMIN_USERNAME`, `ADMIN_PASSWORD` | no | Create an admin user on start |

Visitor demo accounts are limited by the `app.demo.*` settings in
`application.properties`: at most 5 at a time (`max-live`), 2 per IP per hour
(`max-per-ip-per-hour`), deleted after 2 hours (`lifetime`) by a job that
runs every 10 minutes (`cleanup-interval`). Like any Spring property they can
be overridden with environment variables, for example `APP_DEMO_MAX_LIVE=10`.

## API

Interactive docs are served by the app itself: Swagger UI at
[`/swagger-ui.html`](http://localhost:8080/swagger-ui.html) and the OpenAPI
spec at `/v3/api-docs` (also on the [live API](https://gymtracker-backend-zurk.onrender.com/swagger-ui.html)).
Log in, copy the token and use the Authorize button to try requests.

All endpoints except `/login`, `/register` and `/demo` need the header
`Authorization: Bearer <token>`. Request and response bodies are JSON. Times
are local date-times without a zone.

| Method | Path | Description |
|---|---|---|
| POST | `/register` | Create an account, returns `{token}` |
| POST | `/login` | Log in, returns `{token}` |
| POST | `/demo` | Create a temporary demo account, returns `{token, username}`; 429 after 2 per IP per hour, 503 when all demo slots are in use |
| GET | `/api/exercises` | Exercise library |
| POST | `/api/sessions` | Start a workout |
| GET | `/api/sessions` | All workouts, newest first |
| GET | `/api/sessions/{id}` | One workout with exercises and sets |
| POST | `/api/sessions/{id}/exercises` | Add an exercise |
| POST | `/api/sessions/{id}/exercises/{peId}/sets` | Log a set |
| DELETE | `/api/sessions/{id}/exercises/{peId}/sets/{setId}` | Delete a set |
| POST | `/api/sessions/{id}/close` | Finish the workout |
| GET | `/api/stats/prs` | Best e1RM and heaviest set per exercise |
| GET | `/api/stats/exercises/{id}/e1rm` | e1RM history of one exercise |
| GET | `/api/stats/weekly?weeks=8` | Weekly volume and sets per muscle |
| GET | `/api/rest-times` | Rest times the user has set |
| PUT | `/api/rest-times/{exerciseId}` | Set the rest time for an exercise |
| DELETE | `/api/rest-times/{exerciseId}` | Reset to the default |
| GET | `/api/admin/users` | List users (admin) |
| DELETE | `/api/admin/users/{id}` | Delete a user (admin) |

Example:

```bash
TOKEN=$(curl -s -X POST localhost:8080/login -H 'Content-Type: application/json' \
  -d '{"username":"demo","password":"demo1234"}' | jq -r .token)
curl -s localhost:8080/api/stats/prs -H "Authorization: Bearer $TOKEN"
```

## Tests and CI

```bash
./gradlew build
```

runs the format check, unit tests and integration tests.

- **Unit tests** cover the domain rules and calculations: e1RM, PR detection,
  weekly grouping, session rules, rest times.
- **Integration tests** start the whole application against a real
  PostgreSQL 16 container (Testcontainers) and call the API over MockMvc:
  auth, the workout flow, stats, rest times, registration, visitor demos
  and admin. They need Docker.
- **Spotless** with palantir-java-format checks formatting; `./gradlew spotlessApply`
  fixes it.
- **GitHub Actions** runs the build and builds the Docker image on every pull
  request and every push to `master`.

## Known trade-offs

- **Stats are computed in Java.** Every stats request loads the user's
  sessions and walks them in memory instead of aggregating in SQL. That keeps
  the rules (warm-ups, RIR, half sets for secondary muscles) in one readable
  place and easy to unit test. Lazy collections are fetched in batches, so it
  stays at a handful of queries, but with years of data per user this would
  move to SQL aggregation or cached weekly summaries.
- **Free hosting.** The live API runs on Render's free tier and sleeps when
  idle, so the first request can take up to a minute.
- **Token handling.** Tokens are valid for one hour with no refresh token or
  server-side revocation. That is enough for this app, but a logout only
  removes the token on the client.
- **Demo limits live partly in memory.** The cap of 5 demo accounts is
  counted in the database, but the per-IP limit is kept in memory. It resets
  when the server restarts and would not be shared between several instances,
  which is fine for a single free instance.
