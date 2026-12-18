# Pocket Wallet

A personal expense tracker — a full-stack practice project built to learn Spring Boot, React, and Docker Compose end to end.

Add an expense, list expenses newest first, filter by category or keyword, see totals by category, and delete an expense. No login, no multi-user support: it is a single-user local app.

## Tech stack

| Layer | Technology |
| --- | --- |
| Backend | Java 17, Spring Boot 3.5.16, Spring Web, Spring Data JPA, Bean Validation |
| Database | MySQL 8.0 (`expenses` table, Hibernate `ddl-auto: update`) |
| Frontend | React 19, Vite, Tailwind CSS 4 |
| Containers | Docker Compose (MySQL + backend + frontend) |
| Tests | JUnit 5, Mockito, MockMvc, Testcontainers (MySQL dependency present for integration tests) |

## Architecture

```
Browser (React, Vite / nginx)
  -> http://localhost:8080/api/expenses   (Spring Boot, port 8080)
  -> MySQL 8.0, database pocket_wallet   (port 3306)
```

Backend layers, package `com.pocketwallet`:

- `controller/ExpenseController` — REST endpoints only, no business logic
- `service/ExpenseService` — create / list / delete, date defaulting, blank-to-null handling
- `repository/ExpenseRepository` — Spring Data JPA, `findAllByOrderByExpenseDateDesc()`
- `entity/Expense` — JPA entity with `createdAt` / `updatedAt` auditing fields
- `dto/` — `ExpenseRequest` (validated input), `ExpenseResponse` (output), `ApiErrorResponse` (error body)
- `exception/GlobalExceptionHandler` — 404 for unknown id, 400 with field errors for validation failures
- `config/CorsConfig` — allows `http://localhost:5173` (Vite dev) and `http://localhost:80` / `http://localhost` (Docker frontend)

Category totals and percentages are calculated in the frontend (`src/App.jsx`, `useMemo` + `reduce` over the loaded list). There is no backend summary endpoint.

## Features

- Add an expense: title, amount, category, date, note
- List expenses, newest first
- Filter by category (餐飲 / 交通 / 購物 / 娛樂 / 居住 / 醫療 / 其他) or search title, category, and note
- Category totals with percentage of the filtered total
- Delete an expense (with a confirm dialog)
- Validation and clear error responses (see API below)

Not implemented (intentionally out of scope for this practice project): editing an expense, fetching a single expense by id, pagination, authentication.

## API

Base URL: `http://localhost:8080/api/expenses`

| Method | Path | Description | Success |
| --- | --- | --- | --- |
| GET | `/api/expenses` | List all expenses, newest first | 200 |
| POST | `/api/expenses` | Create an expense | 201 |
| DELETE | `/api/expenses/{id}` | Delete an expense | 204 (no body) |

### Create an expense

Request:

```json
{
  "title": "午餐",
  "amount": 120,
  "category": "餐飲",
  "expenseDate": "2026-11-12",
  "note": ""
}
```

Response (201):

```json
{
  "id": 1,
  "title": "午餐",
  "amount": 120,
  "category": "餐飲",
  "expenseDate": "2026-11-12",
  "note": null,
  "createdAt": "2026-11-12T12:00:00",
  "updatedAt": "2026-11-12T12:00:00"
}
```

### Validation rules

- `title`: required, max 100 characters
- `amount`: required, must be at least 0.01
- `category`: optional, max 50 characters; blank is stored as `null`
- `expenseDate`: optional; when omitted, the backend defaults it to today
- `note`: optional, max 255 characters; blank is stored as `null`

### Errors

Delete an unknown id — 404:

```json
{ "message": "找不到記帳紀錄：999", "errors": null }
```

Invalid input — 400:

```json
{
  "message": "輸入資料有誤",
  "errors": { "title": "請輸入標題", "amount": "金額必須大於 0" }
}
```

## Run with Docker Compose (recommended)

Prerequisites: Docker and Docker Compose.

```bash
cp .env.sample .env
# Edit .env and set DB_USERNAME, DB_PASSWORD, DB_ROOT_PASSWORD
docker compose --profile dev up --build
```

All three services use the `dev` profile, so `--profile dev` is required — plain `docker compose up` starts nothing.

- Frontend: http://localhost (port 80)
- Backend: http://localhost:8080/api/expenses
- MySQL: localhost:3306, database `pocket_wallet`

The backend waits for MySQL to become healthy (`mysqladmin ping` healthcheck, `depends_on: service_healthy`). Data is stored in the `db_data` volume.

Optional overrides in `.env`: `DB_PORT` (default 3306), `BACKEND_PORT` (default 8080), `FRONTEND_PORT` (default 80), `VITE_API_BASE_URL` (default `http://localhost:8080`).

Stop and remove containers (keeps the `db_data` volume):

```bash
docker compose --profile dev down
```

## Run locally (without Docker)

Prerequisites: Java 17, Maven, Node.js 22, and a local MySQL 8.0 server.

```bash
cp .env.sample .env
# Edit .env and set DB_USERNAME, DB_PASSWORD, DB_ROOT_PASSWORD
# Create the database first: CREATE DATABASE pocket_wallet CHARACTER SET utf8mb4;
```

Backend (port 8080, connects to `localhost:3306/pocket_wallet`). Spring Boot does not read `.env` by itself, so export the variables first:

```bash
set -a; source .env; set +a
cd backend
./mvnw spring-boot:run
```

Frontend (Vite dev server, port 5173):

```bash
cd frontend
cp .env.example .env   # VITE_API_BASE_URL=http://localhost:8080
npm install
npm run dev
```

Open http://localhost:5173. The frontend calls the backend directly at `VITE_API_BASE_URL`; the Vite `/api` proxy in `vite.config.js` is not used by `src/api/expenses.js`.

## Tests

```bash
cd backend
./mvnw test
```

- `controller/ExpenseControllerTest` — MockMvc tests for list (200), create (201), delete (204)
- `controller/ExpenseControllerErrorTest` — delete an unknown id returns 404; blank title / zero amount / missing amount return 400 with field errors
- `service/ExpenseServiceTest` — create defaults the date to today and turns blank category/note into `null`; delete of an unknown id throws `ResourceNotFoundException`; list returns expenses newest first

## Design decisions

- **Configuration is externalized.** Database credentials come from environment variables (`DB_USERNAME`, `DB_PASSWORD`, `DB_ROOT_PASSWORD`); no password is hardcoded in `application.yml` or `docker-compose.yml`.
- **Validation lives on the DTO**, not in the controller: `ExpenseRequest` carries the Bean Validation annotations, and `GlobalExceptionHandler` turns failures into a single `{ message, errors }` shape the frontend can display.
- **The frontend owns the summary.** Totals by category are computed from the already-loaded list, so no extra backend endpoint was needed for a single-user tracker.
- **Docker healthcheck before backend start.** The backend depends on MySQL with `condition: service_healthy`, so it does not start against a database that is not ready yet.

## AI assistance

I used AI tools to help draft parts of this project, then reviewed the generated code, adjusted it to the design above, and verified the behaviour by running the app and the tests. The architecture, API design, validation rules, and Docker setup are my own decisions.

> If you are reading this as a reviewer: the honest scope is that AI helped with drafting; I own the design and the debugging. Happy to walk through any file and explain why it is written that way.
