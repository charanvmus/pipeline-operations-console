# Pipeline Operations Console

A full-stack console for managing data pipelines: define pipelines, trigger
(simulated) job runs, watch live run status and logs, and review an audit
trail of who did what. Built with Java 21 / Spring Boot 3, React +
TypeScript, and PostgreSQL.

**Speakable description:** "It's a Spring Boot and React console where
operators manage data pipelines, trigger simulated job runs with live status
over Server-Sent Events, and every action lands in an audit log, with
role-based JWT auth. The job execution is simulated in-process, so it doesn't
actually run Airflow or Databricks jobs, and the demo auth isn't production
SSO."

## What it does

- **Pipelines CRUD** — name, description, source/target systems, cron
  schedule, owner, enabled flag. Unique names enforced; deleting a pipeline
  with run history is rejected (disable it instead).
- **Job runs** — trigger a run for an enabled pipeline; a simulated async
  executor progresses it `QUEUED → RUNNING → SUCCEEDED/FAILED` through
  extract/validate/transform/load/quality-check steps with timestamped logs.
  A "simulate failure" option fails the run at the transform step so the
  failure path is demonstrable.
- **Live status** — run updates stream to the UI over Server-Sent Events
  (`GET /api/runs/stream`, JWT sent via fetch streaming); the frontend falls
  back to 2-second polling if the stream fails.
- **Auth + roles** — Spring Security, stateless HS256 JWTs, BCrypt password
  hashing. `ADMIN` (everything, incl. delete), `OPERATOR` (create/edit/
  trigger, view audit), `VIEWER` (read-only). Mutating endpoints enforce
  roles server-side with `@PreAuthorize`.
- **Audit log** — pipeline create/update/delete, run triggers, and login
  success/failure are recorded (actor, action, entity, details, timestamp)
  and queryable via `GET /api/audit` (ADMIN/OPERATOR), shown in the UI.
- **API hygiene** — DTOs only (no entity leakage), Bean Validation, a global
  exception handler returning clean error JSON with per-field errors, and
  pagination (`page`/`size`, capped at 100) on list endpoints.

## Architecture

```mermaid
flowchart LR
  UI["React + TypeScript (Vite)"] -->|REST + JWT| API["Spring Boot 3 API"]
  UI -->|SSE run updates| API
  API --> SEC["Spring Security + JWT filter"]
  API --> SVC["Services: pipelines, runs, audit, auth"]
  SVC --> SIM["Simulated async executor"]
  SVC --> DB[("PostgreSQL via JPA + Flyway")]
  SIM -->|status + logs| DB
  SIM -->|broadcast| API
```

Backend layers: `controller` (REST + error handling) → `service` (business
rules, audit, simulation, SSE) → `repository` (Spring Data JPA) → `domain`
(entities). Schema is owned by Flyway migrations
(`backend/src/main/resources/db/migration/`), Hibernate runs in `validate`
mode. The frontend is a single-page React app with no router dependency;
views are Pipelines, Job runs, and Audit log.

## Demo credentials (local demo only)

Seeded on first start, clearly demo-only — do not reuse anywhere real:

| Username   | Password      | Role     |
| ---------- | ------------- | -------- |
| `admin`    | `admin123`    | ADMIN    |
| `operator` | `operator123` | OPERATOR |
| `viewer`   | `viewer123`   | VIEWER   |

Three sample pipelines are seeded too (two enabled, one disabled).

## Run it

### Option A: Docker Compose (Postgres + backend + frontend)

```bash
cp .env.example .env   # optional; defaults work for a local demo
docker compose up --build
# UI:  http://localhost:3000
# API: http://localhost:8080/actuator/health
```

The frontend container serves the built React app via nginx and proxies
`/api/` to the backend, so the browser only talks to one origin. Postgres
data persists in the `postgres-data` volume; Flyway migrates on startup.

### Option B: Local dev (H2, no Docker)

Requires JDK 21, Maven 3.9+, Node 20+.

```bash
# Backend on the dev profile (in-memory H2, same Flyway migrations)
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
# API on http://localhost:8080

# Frontend (separate terminal; Vite proxies /api to :8080)
cd frontend
npm install
npm run dev
# UI on http://localhost:5173
```

To run the backend against a real Postgres instead, set `DB_URL`,
`DB_USERNAME`, `DB_PASSWORD` (see `.env.example`) and start without the
`dev` profile. The frontend API base is configurable at build time via
`VITE_API_BASE_URL` (empty = same origin / dev proxy).

## API summary

| Method | Path                        | Role            | Notes                          |
| ------ | --------------------------- | --------------- | ------------------------------ |
| POST   | `/api/auth/login`           | public          | Returns JWT + role             |
| GET    | `/api/pipelines`            | any             | Paginated                      |
| GET    | `/api/pipelines/status`     | any             | Counts by state                |
| GET    | `/api/pipelines/{id}`       | any             |                                |
| POST   | `/api/pipelines`            | ADMIN, OPERATOR | Validated; unique name         |
| PUT    | `/api/pipelines/{id}`       | ADMIN, OPERATOR |                                |
| DELETE | `/api/pipelines/{id}`       | ADMIN           | Blocked if runs exist          |
| POST   | `/api/pipelines/{id}/runs`  | ADMIN, OPERATOR | Body: `{"simulateFailure":bool}` |
| GET    | `/api/runs`                 | any             | Filter `pipelineId`/`status`, paginated |
| GET    | `/api/runs/{id}`            | any             | Includes step logs             |
| GET    | `/api/runs/stream`          | any             | SSE stream of run updates      |
| GET    | `/api/audit`                | ADMIN, OPERATOR | Paginated, newest first        |
| GET    | `/actuator/health`          | public          |                                |

## Tests

```bash
cd backend && mvn test      # unit + repository + MockMvc integration on H2
cd frontend && npm run build  # tsc (strict) + Vite production build
```

Test coverage: JWT issue/verify/tamper rejection, pipeline service rules
with mocks (create+ audit, duplicate-name conflict, not-found), a JPA
repository test, and full MockMvc integration tests (401 unauthenticated,
401 bad login, 403 viewer-create, 400 validation with field errors,
create → trigger → run reaches `SUCCEEDED` with audit entries, simulated
failure reaches `FAILED`, pagination shape).

Verified locally on 2026-12-28 (Temurin JDK 21.0.13.1, Maven 3.9.16,
Node 24): `mvn test` — 14 tests run, 0 failures (6 MockMvc integration,
4 JWT unit, 3 service unit, 1 repository); `mvn package` builds the
executable jar; the jar run on the `dev` (H2) profile passed a live API
check — health UP, 401 unauthenticated, operator login, 403 for a viewer
create attempt, trigger returned 202 `QUEUED`, the run progressed to
`SUCCEEDED` with step logs, 7 SSE run events were received, and audit
entries were recorded for logins and the trigger. Frontend: `npm install`,
`npm run build` (tsc strict + Vite) and `npm run lint` pass; the built
assets and the Vite dev server serve with HTTP 200. Docker Compose is
provided but was not run in the verification environment (no Docker
available there), so the Postgres/Compose path is untested end to end;
the same Flyway migrations were exercised against H2.

## Design decisions

- **Simulated executor, honestly labeled.** The point is the operations
  surface (auth, audit, live status, run lifecycle), not a scheduler.
  Runs progress in-process with configurable step delay
  (`SIMULATION_STEP_DELAY_MS`); the trigger API and status model mirror how
  a real Airflow/Databricks integration would be wired.
- **SSE over WebSocket.** Run updates are one-way server→client, so SSE is
  simpler; the frontend uses fetch streaming (not `EventSource`) so the JWT
  stays in the `Authorization` header instead of a query string, with a
  polling fallback.
- **Hand-rolled HS256 JWT** with JDK crypto only (no extra dependency),
  BCrypt for passwords, stateless sessions, CSRF disabled for the token API,
  CORS restricted to configured origins.
- **Flyway owns the schema**, Hibernate validates. The same migrations run
  on Postgres (Compose/production path) and H2 (dev/test profile), which
  keeps local verification Docker-free without a second schema definition.
- **Audit everything mutating**, including failed logins, in the same
  transaction as the change where applicable.

## Honest limits

- Job execution is **simulated** — no Airflow, Databricks, or real data
  movement. Cron schedules are stored, not fired by a scheduler.
- Demo auth only: seeded users, one shared JWT secret from env, no SSO/OIDC,
  no token revocation or key rotation, no user management UI.
- Single-node: SSE emitters and the executor live in one JVM; no clustering,
  queue, or backpressure. Audit log is append-only by convention, not
  tamper-proof.
- No rate limiting, metrics dashboards, or alerting beyond Actuator health.
