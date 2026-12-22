# Volunteer Shift Hub — Spring Boot Lab 02

A Spring Boot REST API for managing organizer profiles (`OrganizerProfile`) and their volunteer shift listings (`VolunteerShift`), backed by a persistent relational database through Spring Data JPA.

## Tech Stack & Project Structure

- **Java**: 21+ (verified on JDK 25.0.2)
- **Spring Boot**: 4.1.2 (Web MVC, Data JPA, Validation)
- **Database**: File-backed H2 relational database (`jdbc:h2:file:./data/volunteershifthub`) so records survive application restarts
- **Base package**: `edu.sst.volunteershifthub`
- **Entry point**: `edu.sst.volunteershifthub.VolunteerShiftHubApplication`

```text
src/main/java/edu/sst/volunteershifthub/
├── VolunteerShiftHubApplication.java
├── controller/
│   ├── OrganizerProfileController.java
│   └── VolunteerShiftController.java
├── dto/
│   ├── OrganizerProfileCreateRequest.java
│   ├── OrganizerProfilePatchRequest.java
│   ├── OrganizerProfileReplaceRequest.java
│   ├── OrganizerProfileResponse.java
│   ├── VolunteerShiftCreateRequest.java
│   ├── VolunteerShiftPatchRequest.java
│   ├── VolunteerShiftReplaceRequest.java
│   └── VolunteerShiftResponse.java
├── entity/
│   ├── OrganizerProfile.java
│   └── VolunteerShift.java
├── repository/
│   ├── OrganizerProfileRepository.java
│   └── VolunteerShiftRepository.java
└── service/
    ├── OrganizerProfileService.java
    └── VolunteerShiftService.java
```

## Setup & Database Instructions

### Prerequisites
- JDK 21 or newer
- Apache Maven 3.9+ (or open the project in IntelliJ IDEA / VS Code with Java & Maven support)

### Run the Application
```bash
mvn spring-boot:run
```

The API starts on `http://localhost:8080`.

### Database Persistence
By default, `src/main/resources/application.properties` configures a file-backed H2 database at `./data/volunteershifthub` with `spring.jpa.hibernate.ddl-auto=update`. Records created through the API are persisted to disk and survive server restarts.

The H2 web console is enabled at `http://localhost:8080/h2-console`:
- **JDBC URL**: `jdbc:h2:file:./data/volunteershifthub`
- **User Name**: `sa`
- **Password**: *(empty)*

To switch to PostgreSQL, add the PostgreSQL driver dependency in `pom.xml` and update `spring.datasource.*` in `application.properties`.

### Run Automated Tests
```bash
mvn test
```

Tests use an isolated in-memory H2 database configured in `src/test/resources/application.properties`.

## API Endpoints

### Organizer Profiles (`/api/profiles`)

| HTTP | Path | Controller Method | Status Codes |
|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `201`, `400`, `409` |
| `GET` | `/api/profiles` | `findAll` | `200` |
| `GET` | `/api/profiles/{id}` | `findById` | `200`, `404` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200`, `400`, `404`, `409` |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200`, `400` |

### Volunteer Shifts (`/api/listings`)

| HTTP | Path | Controller Method | Status Codes |
|---|---|---|---|
| `POST` | `/api/listings` | `create` | `201`, `400`, `404` |
| `GET` | `/api/listings` | `findAll` | `200` |
| `GET` | `/api/listings/{id}` | `findById` | `200`, `404` |
| `PUT` | `/api/listings/{id}` | `replace` | `200`, `400`, `404` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200`, `400`, `404` |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200`, `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200`, `404` |

## Sample Walkthrough Examples

### 1. Create an Organizer Profile (`201 Created`)
```http
POST /api/profiles
Content-Type: application/json

{
  "name": "River Cleanup Collective",
  "email": "river-team@example.test",
  "mission": "Organizes riverside cleanups",
  "causes": ["environment"]
}
```

### 2. Create a Volunteer Shift (`201 Created`)
```http
POST /api/listings
Content-Type: application/json

{
  "title": "Riverside sorting shift",
  "description": "Saturday 09:00 at the east entrance",
  "tags": ["cleanup"],
  "ownerId": 1
}
```

### 3. Search by Tag (case-insensitive exact match)
- `GET /api/profiles/search?tag=EnViRoNmEnT` → returns matching profiles once (`DISTINCT`)
- `GET /api/listings/search?tag=CLEANUP` → returns matching shifts once (`DISTINCT`)
- `GET /api/profiles/search?tag=env` → returns `[]` (partial tags do not match)

### 4. Retrieve Listings by Owner
- `GET /api/listings/by-owner/1` → returns shifts belonging to profile `1`
- `GET /api/listings/by-owner/99999` → returns `404 Not Found` (verifies owner existence first)

## DTO & Update Design Decisions

- **Entity isolation**: Controllers accept request DTOs and return response DTOs only. Entities stay within the service and repository layers.
- **Separate DTOs per operation**: Each resource defines `*CreateRequest`, `*ReplaceRequest`, `*PatchRequest`, and `*Response` in `edu.sst.volunteershifthub.dto`.
- **Generated ID preservation**: IDs are never accepted in write DTOs and are preserved during `PUT` and `PATCH`.
- **Unique contact emails**: `OrganizerProfile.email` has a database unique constraint and is checked case-insensitively via `findByEmailIgnoreCase`, returning `409 Conflict` on duplicates.
- **PUT vs PATCH & explicit `null` handling**:
  - `PUT` replaces the full editable state of the resource (`name`, `email`, `mission`, `causes` for profiles; `title`, `description`, `tags`, `ownerId` for shifts). Required fields cannot be blank or null.
  - `PATCH` applies partial updates. **Omitted or explicit `null` fields are ignored and left unchanged**, preserving existing values. Any non-null field supplied is validated (non-blank strings, valid email with uniqueness check, non-blank tag entries, and existing `ownerId`).
- **Tag normalization**: Tags are trimmed, checked to be non-blank, and deduplicated case-insensitively on write. Custom JPQL queries use bound `:tag` parameters with `LOWER(...) = LOWER(:tag)` and `SELECT DISTINCT`.
- **Errors without a global handler**: `ResponseStatusException` is used directly in the service layer for `400 Bad Request`, `404 Not Found`, and `409 Conflict`.

## Verification Checklist & Postman Collection

Import [`postman/VolunteerShiftHub-Lab02.postman_collection.json`](postman/VolunteerShiftHub-Lab02.postman_collection.json) into Postman to run all requests manually.

## Verification Results

`mvn test` passed with **3/3 tests green** (`BUILD SUCCESS`) covering:
- Create, list, retrieve, replace (`PUT`), patch (`PATCH`), and search for both modules
- Mixed-case exact tag search and partial/no-match empty array (`[]`)
- Lookup by existing owner (`200`) and unknown owner (`404`)
- Duplicate contact email on create and update (`409`)
- Invalid inputs (`400`) and missing records (`404`)
- Explicit `null` fields in `PATCH` preserve existing values
- File-backed H2 persistence across restarts
