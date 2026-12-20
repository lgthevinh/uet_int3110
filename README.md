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

The server starts at `http://localhost:8080` with an in-memory H2 database. Uploaded files are stored in `./storage/`.

Demo accounts (password `password123`): students `24020001`, `24020002` (cohort K69), `22020003` (K67, not eligible), `24020004` (locked); `supervisor1`; `coordinator1`. Round 1 is open for registration, round 2 is closed.

```bash
curl -c cookies -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
     -d '{"username":"24020001","password":"password123"}'
curl -b cookies 'localhost:8080/api/rounds/1/positions?keyword=alpha'
curl -b cookies -X POST localhost:8080/api/rounds/1/applications \
     -F 'application={"positionIds":[3,1]};type=application/json' -F files=@cv.pdf
```

## Project structure

Packages and classes follow the Class Design document (`Class_Design_v1.docx`); entity attributes and columns follow the Database Design.

```
src/main/java/com/example/
├── presentation/                         REST endpoints, SecurityGateway, SessionSecurityContext, error handling
├── application/                          AccessControl, BusinessRuleValidator
│   ├── authentication/                   LoginController, AuthenticationService
│   └── registrationmanagement/           InternshipRegistrationController and its DTOs
├── domain/{user,internship,registration} entities and enumerations
├── persistence/                          DB<T, ID> and the UserDB, InternshipManagementDB, RegistrationDB repositories
└── service/filestorage/                  FileStorageService subsystem
```

Only the classes, attributes and operations used by the two use cases are implemented. Not included: `submitSupplement` and `listNotifications` of `InternshipRegistrationController` (they need the NotificationService subsystem), the `Company` subclass, and the `created_by` / `reviewed_by` columns that reference coordinator profiles. `SessionSecurityContext.restore()` is performed by Spring Security's `SecurityContextHolderFilter`.
