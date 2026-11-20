# RoomBook — Practice 4: PostgreSQL, Spring Data JPA, Flyway

Practice 4 moves RoomBook from in-memory storage to PostgreSQL. The REST API from SIS 1 stays the same, except that the list endpoints are now paged.

## Run

```bash
docker compose up -d                                   # PostgreSQL 17 on :5432 (db/user roombook)
DB_PASSWORD=roombook ./mvnw spring-boot:run            # dev profile, port 8080, with seed data
./mvnw clean verify                                    # 38 tests; Testcontainers starts its own PostgreSQL (Docker required)
```

| Variable | Default | Purpose |
|---|---|---|
| `DB_PASSWORD` | none (required) | database password, never stored in Git |
| `DB_HOST` / `DB_PORT` / `DB_USER` | `localhost` / `5432` / `roombook` | connection |
| `DB_NAME` | `roombook` (dev), `roombook_test` (test) | a separate database per profile |

If `DB_PASSWORD` is missing, start-up fails immediately with *"no password was provided"*.

## What was done (checklists on slides 30 for week 5 and 31 for week 6)

- **DataSource per profile, password from an env var.** HikariCP uses `roombook-pool`, max 10 connections, and a 3 s `connection-timeout` so the app fails fast.
- **Entities.** `Room` uses an `IDENTITY` id. `Booking` uses a `SEQUENCE` (`bookings_seq`, `INCREMENT BY 50` = `allocationSize`) so ids are fetched in batches. `TimeSlot` is an `@Embeddable` record. `@ManyToOne(fetch = LAZY)` points to the room.
- **Repositories.**
  - `RoomRepository` has derived queries: `findByBuildingIgnoreCase`, `findByCapacityGreaterThanEqual`, `findByBuildingIgnoreCaseAndCapacityGreaterThanEqual`, `findByBuildingIgnoreCaseAndNumberIgnoreCase`. It also has `findWithLockById` with `@Lock(PESSIMISTIC_WRITE)`, so two parallel bookings for the same room cannot both pass the overlap check.
  - `BookingRepository` has `@Query` methods: `findOverlapping` (JPQL) and `findAllWithRoom` (`join fetch`, with a separate `countQuery`).
- **Paging and sorting.** `GET /api/v1/rooms` and `GET /api/v1/bookings` take `Pageable` with `@PageableDefault(size = 20, sort = "id")` and return `PagedModel`. Page size is capped at `roombook.max-page-size` (20 in dev, 5 in test). An unknown `sort` field returns 400 ProblemDetail.
- **Transactions.** Services are annotated `@Transactional(readOnly = true)` at class level, and write methods have their own `@Transactional`.
- **`ddl-auto: validate`, `open-in-view: false`.** Flyway owns the schema, and Hibernate only checks that the entities match it.
- **Flyway**:
  - `db/migration/V1__create_core_tables.sql` builds the whole schema from an empty database, including CHECK constraints, a unique index on `(lower(building), lower(number))`, and an index on `(room_id, starts_at)`.
  - `db/migration/V2__rooms_reference_data.sql` holds reference data (5 rooms). It runs in every profile.
  - `db/seed/R__demo_bookings.sql` holds demo bookings. It is a repeatable migration and is idempotent (`WHERE NOT EXISTS`). It is in `flyway.locations` only for the `dev` profile.
- **No N+1.** `GET /api/v1/bookings` runs a single SQL statement, because of `join fetch b.room`. You can see it in the dev log (`show-sql`).

```bash
curl 'localhost:8080/api/v1/rooms?building=Main&minCapacity=50'
curl 'localhost:8080/api/v1/rooms?page=0&size=2&sort=capacity,desc'
curl 'localhost:8080/api/v1/bookings?size=1000'        # page.size is capped at 20
```

## Tests

- `TestcontainersConfiguration` provides `PostgreSQLContainer("postgres:17-alpine")` with `@ServiceConnection`, so Flyway runs the real migrations on every test run.
- Controller tests (`@SpringBootTest` + MockMvc, `@Transactional`) roll back after each test.
- `BookingServiceTest` is a pure unit test with Mockito, without Spring.
- `RoomBookApplicationTests.flywayAppliedSchemaAndReferenceData` checks that migrations V1 and V2 were applied.

The HTTP collection `http/roombook.http` from SIS 1 still works. The list endpoints now return `{"content": [...], "page": {...}}`.
