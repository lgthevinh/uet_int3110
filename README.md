# Internship Management System

Demo Spring Boot backend for the OOAD course project (INT3110, Group 3), implementing two use cases from the Use Case Design document:

- **Login**: session-based authentication. Accounts are issued by the system, so there is no sign-up.
- **Internship registration**: view a registration round, search positions, preview and submit an application with attached documents.

## Requirements

- JDK 25

## Run

```bash
./gradlew bootRun
```

The server starts at `http://localhost:8080`. Uploaded files are stored in `./storage/`.

## Project structure

```
src/main/java/com/example/
├── controller/           REST controllers and error handling   (Presentation)
├── security/             Spring Security configuration          (Presentation)
├── application/          use-case services, access control, business rules (Application)
├── domain/               entities: user, internship, registration (Domain)
├── persistence/          Spring Data repositories                (Persistence)
└── service/filestorage/  file storage subsystem                  (Services)
```
