# RoomBook — Practice 6: Swagger UI and a resilient outbound call

Practice 6 adds two things. The whole API is documented in Swagger UI. RoomBook also calls an external service, the KBTU timetable, with timeouts taken from configuration and a fallback for when it fails. The Practice 5 aspects and cache and the SIS 2 layers are unchanged (details below).

## Swagger UI / OpenAPI

- **Swagger UI:** <http://localhost:8080/swagger-ui.html>
- **OpenAPI JSON:** <http://localhost:8080/v3/api-docs/v1>

- `OpenApiConfig`:
  - `OpenAPI` bean: title "RoomBook API", version 1.0.0, contact.
  - A `bearer` (JWT) security scheme, declared now so it works in week 12.
  - `GroupedOpenApi` group `v1` for `/api/v1/**`.
- Each controller has `@Tag`. Each operation has `@Operation` and an `@ApiResponse` for every status (200/201/204/400/404/409), with errors declared as `application/problem+json` → `ProblemDetail`.
- `OpenApiDocsIT` checks that every path appears in `/v3/api-docs/v1`, together with the 400/404/409 responses and the `ProblemDetail` schema.

## Outbound call: KBTU timetable (ACL, slide 24 of weeks 6–7)

```
booking/domain   Timetable (port) → BlockedSlots(slots, fromFallback), BlockedTime(slot, reason)
booking/infra/timetable
  TimetableClient        @HttpExchange("/api/rooms") — GET /{building}/{number}/pairs?date=YYYY-MM-DD
  TimetableClientConfig  RestClient + JDK request factory, HttpClientSettings.withConnectTimeout/withReadTimeout
  TimetableProperties    roombook.timetable.base-url / connect-timeout (1s) / read-timeout (2s)
  TimetableAdapter       implements Timetable: TimetablePair → BlockedTime; any RestClientException → fallback
```

The client is used in two places:
- **`GET /api/v1/rooms/{id}/blocked-slots?date=2026-12-01`** returns the room's pairs for that day. The response has `source: "timetable"` when the data is live, or `source: "fallback"` with an empty list when the timetable service did not answer.
- A booking can last at most 12 hours (`Booking.confirm` → `400 business-rule`). Without this limit, a booking spanning several years would call the timetable once for every day while holding the room lock.
- **`POST /api/v1/bookings`** returns `409 timetable-conflict` when the slot overlaps a pair. If the timetable is unavailable, the booking is still accepted without this check and a WARN is logged ("fail-open", as agreed in the design).

### Run the fake timetable service

```bash
docker compose up -d
DB_PASSWORD=roombook ./mvnw spring-boot:run
curl 'localhost:8080/api/v1/rooms/1/blocked-slots?date=2026-12-01'   # "source":"fallback" (the timetable is not running)
docker run --rm -p 8089:8080 -v "$PWD/wiremock:/home/wiremock" wiremock/wiremock:3.9.1
curl 'localhost:8080/api/v1/rooms/1/blocked-slots?date=2026-12-01'   # "source":"timetable", 2 pairs
curl 'localhost:8080/api/v1/rooms/2/blocked-slots?date=2026-12-01'   # the stub answers after 3 s → read timeout 2 s → fallback
```

`wiremock/mappings/pairs.json` defines three cases: Main-501 has two pairs, Main-502 answers slowly (`fixedDelayMilliseconds: 3000`), and every other room has none.

### Tests for the failure path

`TimetableAdapterTest` starts a real HTTP server (the JDK's `HttpServer`) and runs the production `TimetableClientConfig` against it:
- success: pairs are mapped to `BlockedTime`, and the query is sent as `date=2026-12-01` (this test caught a bug where the date was formatted for the locale)
- a response slower than the read timeout → fallback in under 1.5 s
- the server is stopped → fallback
- a 503 response → fallback

There are also `BookRoomServiceTest.rejectsSlotBlockedByTimetable` / `booksWhenTimetableUnavailable` and `BookingControllerTest.blockedSlots*` / `timetableConflictIs409`.

`./mvnw clean verify` runs 92 tests.

---

## SIS 2 base: layered architecture and tests

The project is split into features (bounded contexts), and each feature is split into layers. Mappers sit between DTO, domain and entity. Testing covers unit tests, MockMvc slices, and integration tests on real PostgreSQL, plus a JaCoCo report. The REST contract from SIS 1 / Practice 4 has not changed.

## Run

```bash
./mvnw clean verify              # 70 tests: unit + slice (surefire) and *IT (failsafe, Testcontainers; Docker required)
open target/site/jacoco/index.html
docker compose up -d && DB_PASSWORD=roombook ./mvnw spring-boot:run
```

## Structure (slides 25–28, week 7)

```
kz.kbtu.roombook
├── booking                      ← the context with real rules: separate domain, ports and adapters
│   ├── web     BookingController, RoomBookingsController, BookingApiMapper (MapStruct), dto/
│   ├── app     BookRoomService (book / changeStatus / delete), BookingQueryService, BookRoomCommand
│   ├── domain  Booking (aggregate, rules confirm()/changeStatus()), TimeSlot, RoomRef, BookingStatus,
│   │           ports: BookingRepository, RoomCatalog         ← plain Java, no JPA or Spring annotations
│   └── infra   BookingEntity (JPA), SpringDataBookings, JpaBookingRepository, JpaRoomCatalog,
│               BookingEntityMapper (MapStruct)               ← adapters that implement the ports
├── room                         ← Facilities: simple CRUD (slide 27: "keep Facilities as simple CRUD")
│   ├── web     RoomController, RoomApiMapper (MapStruct), dto/
│   ├── app     RoomService, RoomCommand, RoomFilter
│   └── infra   RoomEntity, RoomRepository (Spring Data)
├── notify      NotificationSender, Email/Telegram, BookingNotifier
├── common      domain exceptions, web/ApiExceptionHandler (ProblemDetail)
├── validation  @ValidTimeRange
└── config      RoomBookProperties, InfrastructureConfig
```

Mapping flow:

```
CreateBookingRequest ─BookingApiMapper─▶ BookRoomCommand ─▶ Booking (domain) ─BookingEntityMapper─▶ BookingEntity
BookingResponse     ◀─BookingApiMapper── Booking (domain) ◀─BookingEntityMapper── BookingEntity
```

Rules:
- Controllers never call repositories, and `booking.web` does not know about `infra`.
- No `@Entity` is ever returned in a response.
- `@Transactional` appears only on the `app` services.
- `Booking` references a room through `RoomRef` (id, label, capacity) instead of an object link (anti-pattern 4 from slide 29).
- MapStruct runs with `defaultComponentModel=spring` and `unmappedTargetPolicy=ERROR`, so an unmapped field fails the build.

## Tests

| Level | Class | What it checks |
|---|---|---|
| Domain (JUnit) | `TimeSlotTest`, `BookingTest` | overlap and adjacent slots, capacity, status |
| Service (Mockito) | `BookRoomServiceTest` | `ArgumentCaptor` on `save`, conflict → no save and no notification, capacity, cancel/reconfirm, not found |
| Service (Mockito) | `RoomServiceTest` | filter → the matching derived query, duplicate, delete of a room that has bookings |
| Web slice (`@WebMvcTest`) | `BookingControllerTest`, `RoomControllerTest` | statuses, `Location`, DTO → command mapping, ProblemDetail format (type/title/status/errors/instance), paging |
| Repository IT (`@DataJpaTest` + Testcontainers) | `BookingPersistenceIT` | round-trip through the mapper, `findOverlapping` only returns CONFIRMED overlaps, `findAll` = 2 SQL statements (page + count, no N+1) |
| API IT (`@SpringBootTest` + MockMvc + PostgreSQL) | `RoomApiIT`, `BookingApiIT`, `RoomBookApplicationIT` | the whole contract end to end, plus Flyway V1–V2 |

JaCoCo (`prepare-agent` + `report` in the `verify` phase) covers both surefire and failsafe: 94% instructions and 62% branches.
