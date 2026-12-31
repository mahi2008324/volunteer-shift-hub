# Volunteer Shift Hub — Spring Boot Lab 03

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
│   ├── ErrorResponse.java
│   ├── OrganizerProfileCreateRequest.java
│   ├── OrganizerProfilePageResponse.java
│   ├── OrganizerProfilePatchRequest.java
│   ├── OrganizerProfileReplaceRequest.java
│   ├── OrganizerProfileResponse.java
│   ├── VolunteerShiftCreateRequest.java
│   ├── VolunteerShiftPageResponse.java
│   ├── VolunteerShiftPatchRequest.java
│   ├── VolunteerShiftReplaceRequest.java
│   └── VolunteerShiftResponse.java
├── entity/
│   ├── OrganizerProfile.java
│   └── VolunteerShift.java
├── exception/          # custom exceptions + GlobalExceptionHandler
├── repository/
│   ├── OrganizerProfileRepository.java
│   └── VolunteerShiftRepository.java
├── service/
│   ├── OrganizerProfileService.java
│   └── VolunteerShiftService.java
└── validation/         # TrimmedSize, NoExplicitNulls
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
| `GET` | `/api/profiles` | `findAll` | `200`, `400` |
| `GET` | `/api/profiles/{id}` | `findById` | `200`, `400`, `404` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200`, `400`, `404`, `409` |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200`, `400` |

### Volunteer Shifts (`/api/listings`)

| HTTP | Path | Controller Method | Status Codes |
|---|---|---|---|
| `POST` | `/api/listings` | `create` | `201`, `400`, `404` |
| `GET` | `/api/listings` | `findAll` | `200`, `400` |
| `GET` | `/api/listings/{id}` | `findById` | `200`, `400`, `404` |
| `PUT` | `/api/listings/{id}` | `replace` | `200`, `400`, `404` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200`, `400`, `404` |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200`, `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200`, `400`, `404` |

### Pagination

All five collection routes accept `page` (default `0`, minimum `0`) and `size` (default `10`, range `1`-`100`), sort by ID ascending, and return:

```json
{ "content": [], "page": 0, "size": 10, "totalElements": 0, "totalPages": 0, "first": true, "last": true }
```

An out-of-range page returns `200` with empty `content` and correct totals.

### Errors

Every error uses the same shape. `errors` is `{}` when no specific field is at fault.

```json
{ "status": 400, "message": "Validation failed", "path": "/api/profiles", "errors": { "name": "name is required" } }
```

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
- `GET /api/profiles/search?tag=env` → returns an empty page (partial tags do not match)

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
  - `PATCH` applies partial updates. Omitted fields are unchanged, explicit `null` is rejected with `400`, `[]` clears tags, and `{}` is a valid no-op.
- **Tag normalization**: Tags are trimmed, checked to be non-blank, and deduplicated case-insensitively on write. Custom JPQL queries use bound `:tag` parameters with `LOWER(...) = LOWER(:tag)` and `SELECT DISTINCT`.
- **Central error handling**: Services throw custom exceptions and `GlobalExceptionHandler` maps them to `ErrorResponse`. Unexpected exceptions are logged and return a generic `500`.

## Verification

- `mvn test` covers valid Lab 02 requests, invalid POST/PUT/PATCH, IDs and paging, all five paginated routes, missing resources, duplicate email, malformed requests, 405/406/415, and the simulated 500.
- Import [`postman/VolunteerShiftHub-Lab03.postman_collection.json`](postman/VolunteerShiftHub-Lab03.postman_collection.json) and run the whole collection in order against the running app. Each request checks its expected status.
