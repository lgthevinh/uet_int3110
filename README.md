# Internship Management System

Demo of the OOAD course project (INT3110) with React client, Spring Boot server and PostgreSQL. It implements two use cases:

- **Login**: session-based sign-in with accounts issued by the system.
- **Internship registration**: view a round, search positions, preview and submit an application with documents, send a requested supplement, and read notifications.

## Run

Requires Docker and Make.

```bash
make run
```

Without Make, use `docker compose up --build`.

Open `http://localhost:8080`. This starts the app, which serves both the client and the API, and PostgreSQL. Flyway creates the schema on the first start, and an empty database is filled with demo data.

To start over with fresh data, run `docker compose down -v`.

## Develop

Requires JDK 25, Docker and Node.js 24. Start only the database in Docker, then the server:

```bash
docker compose up -d postgres
cd server
./gradlew bootRun
```

In a second terminal:

```bash
cd client
npm install
npm run dev
```

Open `http://localhost:5173`. The client forwards `/api` to the server at `http://localhost:8080`; PostgreSQL listens at `localhost:5433`. Uploaded files are stored in `server/storage/`.

## Demo data

Every account uses the password `password123`.

| Username | Description |
|---|---|
| `24020001` | Student who has not registered yet |
| `24020002` | Student whose application needs a supplement |
| `22020003` | Student outside the target cohorts |
| `24020004` | Student with a locked account |
| `supervisor1`, `coordinator1` | Staff accounts for the login use case |

"Internship round 2 - 2026/2027" is open for registration and has id 1. "Internship round 1 - 2026/2027" is closed and has id 2.

## API

| Method and path | Operation |
|---|---|
| `POST /api/auth/login` | sign in |
| `GET /api/auth/me` | current account |
| `POST /api/auth/logout` | sign out |
| `GET /api/student/rounds` | list published rounds |
| `GET /api/student/rounds/{roundId}` | view a round |
| `GET /api/student/rounds/{roundId}/positions?criteria=` | search positions |
| `GET /api/student/rounds/{roundId}/application` | view the student's application |
| `GET /api/student/rounds/{roundId}/notifications` | read notifications |
| `POST /api/student/rounds/{roundId}/applications/preview` | check an application |
| `POST /api/student/applications` | submit an application |
| `POST /api/student/applications/{applicationId}/supplement` | send a supplement |

Every `POST` needs the CSRF token: the server sends it in the `XSRF-TOKEN` cookie and expects it back in the `X-XSRF-TOKEN` header.

```bash
curl -c cookies localhost:8080/api/auth/me
TOKEN=$(awk '/XSRF-TOKEN/ {print $7}' cookies)
curl -b cookies -c cookies localhost:8080/api/auth/login -H "X-XSRF-TOKEN: $TOKEN" \
     -H 'Content-Type: application/json' -d '{"username":"24020001","password":"password123"}'
curl -b cookies 'localhost:8080/api/student/rounds/1/positions?criteria=alpha'
curl -b cookies localhost:8080/api/student/applications -H "X-XSRF-TOKEN: $TOKEN" \
     -F 'application={"roundId":1,"mode":"PREFERENCE","positionIds":[3,1]};type=application/json' \
     -F 'files=@cv.pdf;type=application/pdf'
```

## Test

```bash
cd server
./gradlew test
```

The tests call the REST API against a temporary PostgreSQL container.

## Project structure

```
server/src/main/java/com/example/internship/
├── controller/   endpoints and use case controllers, in authentication/ and registration/
├── security/     sessions, access rules
├── validation/   input and business rules
├── service/      authentication, file storage
├── repository/   database access
├── entity/       tables, with enums/
├── dto/          request and response data
└── exception/    error handling

client/src/
├── pages/        login and registration pages
├── boundary/     boundary class of each use case, calls the REST client
├── components/   forms used by the pages
└── api/          REST client and types
```

Class names follow Class Design: a `Boundary` sends the user's requests and passes on the results, an `Endpoint` receives HTTP requests, a `Controller` runs the use case.

The SQL scripts are in `server/src/main/resources/db/migration/`: tables in V1, functions, procedures and triggers in V2.
