## Todo Service

Simple Spring Boot backend service for managing a to‑do list.

Each to‑do item has:
- description (max 500 characters)
- status: `NOT_DONE`, `DONE`, `PAST_DUE`
- creation date‑time
- due date‑time (optional)
- date‑time when the item was marked as done

The service exposes a REST API to:
- add an item
- change description of an item
- change status from `NOT_DONE` to `DONE`
- list all items (paged) with optional filter for pending (not done) items
- get details of a specific item

Additional behaviour:
- Items whose due date has passed are automatically marked as `PAST_DUE` by a scheduled background job (runs every 60 seconds).
- Items in `PAST_DUE` state cannot have their status changed via the REST API.
- Once marked `DONE`, an item cannot be reverted back to `NOT_DONE`.
- Redundant status transitions (e.g. `NOT_DONE` → `NOT_DONE`) are rejected.

### Assumptions

- In‑memory H2 database is sufficient (data is lost on restart).
- `PAST_DUE` status is maintained by the system only and cannot be set directly by clients.
- No authentication or authorization is required.
- Pagination defaults to page size 20, sorted by `createdAt`. Override with `page`, `size`, and `sort` query parameters.

---

## Tech stack

- **Runtime**: Java 25
- **Frameworks**:
  - Spring Boot 4 (Web MVC, Actuator, Data JPA, Validation)
  - Spring Scheduling
- **Database**: H2 in‑memory (JPA/Hibernate)
- **Build tool**: Gradle
- **Testing**:
  - JUnit 5 + Mockito (unit tests)
  - Spring Boot Test + MockMvc (integration tests)

---

## Build the service

```bash
./gradlew clean build
```

This compiles the code, runs tests, and produces a runnable JAR under `build/libs/`.

---

## Run automatic tests

```bash
./gradlew test
```

---

## Run the service locally

### Using Gradle

```bash
./gradlew bootRun
```

To enable the H2 console and verbose SQL logging, activate the `dev` profile:

```bash
./gradlew bootRun --args='--spring.profiles.active=dev'
```

The service starts on `http://localhost:8080`.
The H2 console (dev profile only) is at `http://localhost:8080/h2-console`.

### Using the built JAR

```bash
java -jar build/libs/todo-service-0.0.1-SNAPSHOT.jar
```

### Using Docker

Build the image:

```bash
docker build -t todo-service .
```

Run the container:

```bash
docker run --rm -p 8080:8080 --name todo-service todo-service
```

---

## API reference

### Create a todo

```bash
curl -X POST http://localhost:8080/api/todos \
  -H "Content-Type: application/json" \
  -d '{"description": "Buy groceries", "dueAt": "2026-03-05T18:00:00"}'
```

`dueAt` is optional. If provided, it must be in the present or future.

### Get a todo by id

```bash
curl http://localhost:8080/api/todos/1
```

### List all todos (paginated)

```bash
curl http://localhost:8080/api/todos
```

With custom page size and sorting:

```bash
curl "http://localhost:8080/api/todos?page=0&size=10&sort=dueAt,asc"
```

Filter for pending (not done) items only:

```bash
curl "http://localhost:8080/api/todos?pending=true"
```

### Update description

```bash
curl -X PATCH http://localhost:8080/api/todos/1/description \
  -H "Content-Type: application/json" \
  -d '{"description": "Buy groceries and cook dinner"}'
```

### Mark as done

```bash
curl -X PATCH http://localhost:8080/api/todos/1/status \
  -H "Content-Type: application/json" \
  -d '{"status": "DONE"}'
```

### Mark as not done

```bash
curl -X PATCH http://localhost:8080/api/todos/1/status \
  -H "Content-Type: application/json" \
  -d '{"status": "NOT_DONE"}'
```

---

## Actuator endpoints

Health check (includes database and disk space indicators):

```bash
curl http://localhost:8080/actuator/health
```

Available metrics:

```bash
curl http://localhost:8080/actuator/metrics
```

Specific metric (e.g. JVM memory):

```bash
curl http://localhost:8080/actuator/metrics/jvm.memory.used
```
