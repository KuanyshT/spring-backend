# RoomBook — Practice 7: users, password encoding, JWT login, role rules

Practice 7 builds on SIS 3 (described below) and adds:
- a user store with bcrypt passwords
- `POST /api/auth/login`, which returns an RS256-signed JWT
- stateless access rules with JWT, where `DELETE /api/v1/rooms/{id}` is allowed only for `ADMIN`

## Keys and secrets

JWT tokens are signed with an RSA key pair (RS256, slide 22 of week 12). The keys are read from PEM files through the typed `RsaKeyProperties` (`roombook.jwt.*`). They are not stored in Git: `keys/` is listed in `.gitignore`.

```bash
mkdir -p keys
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out keys/private.pem
openssl rsa -in keys/private.pem -pubout -out keys/public.pem
docker compose up -d
DB_PASSWORD=roombook ./mvnw spring-boot:run                 # dev: JWT_KEY_DIR defaults to ./keys
JWT_KEY_DIR=/run/secrets/jwt DB_PASSWORD=… java -jar target/roombook-0.0.1-SNAPSHOT.jar --spring.profiles.active=test
```

| Variable | Purpose |
|---|---|
| `JWT_KEY_DIR` | folder containing `private.pem` / `public.pem`. Outside dev there is no default, so the app will not start without it |
| `DB_PASSWORD` | database password, no default |

Tests use their own test key pair from `src/test/resources/jwt/`, wired in through `src/test/resources/config/application-test.yml`.

## Users and roles

`V4__users_and_roles.sql` creates `app_user` (username, `password_hash`, enabled) and `user_role` (STUDENT | ADMIN). It also seeds two demo users with `{bcrypt}` hashes (cost 10):

| username | password | role |
|---|---|---|
| `student@kbtu.kz` | `student123` | STUDENT |
| `admin@kbtu.kz` | `admin123` | ADMIN |

These are demo accounts. In production, the seed would be replaced by a migration that has no passwords.

- `user/JpaUserDetailsService` implements `UserDetailsService` on top of `AppUserRepository`. `AppUser` does not implement `UserDetails`, so the hash cannot leak into JSON.
- `config/AuthConfig` defines `PasswordEncoderFactories.createDelegatingPasswordEncoder()` (`{bcrypt}`) and a `ProviderManager(DaoAuthenticationProvider)`.

## Login → JWT

```bash
curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
     -d '{"username":"student@kbtu.kz","password":"student123"}'
# {"accessToken":"eyJ…","tokenType":"Bearer","expiresIn":900}
TOKEN=…; curl -X POST localhost:8080/api/v1/bookings -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
     -d '{"roomId":3,"purpose":"Study","start":"2026-12-10T13:00:00","end":"2026-12-10T14:00:00","attendees":2}'
```

- `TokenService` builds the claims `iss=roombook`, `sub=<username>`, `roles=["ROLE_STUDENT"]` and `iat`. The `exp` claim is set to `iat + 15 min`. The token is signed by `NimbusJwtEncoder` with the private key.
- `JwtDecoder` checks the signature with the public key, plus `exp` and `iss`.
- `JwtAuthenticationConverter` turns the `roles` claim into authorities with no extra prefix. Without it every ADMIN would get 403 (slide 23).
- A wrong password and an unknown user return the same 401 `Invalid username or password`, so the response cannot be used to find out which usernames exist.

## Access rules (`config/SecurityConfig`)

| Request | Who |
|---|---|
| `POST /api/auth/login`, `GET /api/v1/**`, Swagger UI / `/v3/api-docs/**` | everyone |
| `DELETE /api/v1/rooms/**` | `ADMIN` only (otherwise 403) |
| `PATCH` / `DELETE /api/v1/bookings/{id}` | the booking's organizer or `ADMIN` (otherwise 403). This uses `@PreAuthorize("hasRole('ADMIN') or @bookingGuard.isOwner(#id, authentication)")` on `BookRoomService` |
| any other request | any valid token (otherwise 401) |

- The session policy is `STATELESS` and CSRF is turned off. That is safe here because the token travels in a header, not in a cookie (slide 26).
- The `organizer` of a booking is taken from the token's `sub`. An `organizer` field in the request body is ignored, so nobody can book on someone else's behalf (slide 9).
- 401 and 403 responses are `application/problem+json` in the same format as every other error. 401 also carries the header `WWW-Authenticate: Bearer`.
- In Swagger UI, the **Authorize** button accepts the token through the `bearer` scheme. 401 and 403 responses are documented.

## Proof: 401 / 403 / 2xx

- `http/roombook.http` starts with logins as STUDENT and ADMIN, stores `studentToken` / `adminToken`, and has examples for 401 (no token, wrong password) and 403 (a STUDENT deleting a room).
- `security/SecurityFlowIT` does real logins against the seeded users, then checks:
  - DELETE without a token → 401
  - DELETE as STUDENT → 403
  - DELETE as ADMIN → 204
  - GET is public
  - POST booking without a token → 401
  - the organizer comes from the token
  - a malformed token → 401
  - an expired token → 401
- `SecurityFlowIT` also covers ownership: a STUDENT gets 403 on someone else's booking, the owner can cancel their own, ADMIN can delete any booking, and an id that does not exist gives 404 rather than 403.
- `security/RoomSecurityTest` is a `@WebMvcTest` with `@Import(SecurityConfig.class)` and `jwt()` (slide 17).
- `auth/AuthControllerIT`:
  - the JWT is RS256, with `sub`, `roles=[ROLE_ADMIN]`, `iss` and a 15-minute lifetime
  - an identical 401 for a wrong password and for an unknown user
  - 400 for blank fields
  - the seeded users have bcrypt hashes and the right roles

A finding from the tests: Spring Security 7 adds a `FACTOR_PASSWORD` authority after a password login, so `TokenService` writes only `ROLE_*` values into the `roles` claim.

`./mvnw clean verify` runs 126 tests.

---

## SIS 3 base

## Start locally (PostgreSQL + Kafka)

```bash
docker compose up -d                       # postgres:17-alpine :5432 + apache/kafka:3.9.0 (KRaft, single node) :9092
DB_PASSWORD=roombook ./mvnw spring-boot:run      # dev profile reads JWT keys from ./keys
./mvnw clean verify                        # 105 tests (SIS 3); Testcontainers starts its own PostgreSQL + Kafka (Docker required)
```

The Kafka address comes from `KAFKA_BOOTSTRAP_SERVERS` and defaults to `localhost:9092`.

## Kafka: event-driven notifications

```
BookRoomService.book ──publishEvent──▶ BookingEventsRelay (@TransactionalEventListener, AFTER_COMMIT)
                                         └─▶ BookingEventsProducer ──KafkaTemplate──▶ topic roombook.booking-confirmed (3 partitions)
                                                                                     key = bookingId
notify/BookingConfirmedListener  @KafkaListener(groupId = "roombook-notifications")
   ├─ schemaVersion != 1 → UnsupportedEventException (not retried) ─┐
   ├─ ProcessedEvents.markIfNew(eventId): INSERT … ON CONFLICT DO NOTHING → duplicates skipped
   └─ BookingNotifier → Email (@Primary) + Telegram (conditional)    │
DefaultErrorHandler: FixedBackOff(1000 ms, 2 retries) → DeadLetterPublishingRecoverer ─┴─▶ roombook.booking-confirmed.DLT
notify/DeadLetterListener  @KafkaListener(groupId = "roombook-dlt") → ERROR "DEAD LETTER key=… exception=…"
```

`BookingConfirmed` (event design checklist, slide 9):
- fields: `eventId` (UUID, used for de-duplication), `occurredAt`, `schemaVersion`, `bookingId` (the aggregate id and Kafka key), `roomId`, `roomLabel`, `organizer`, `purpose`, `start`, `end`, `attendees`
- it carries enough data that the consumer never has to call back

Configuration:
- Producer: `JacksonJsonSerializer`, `acks: all`, `spring.json.add.type.headers: false`, so the consumer does not depend on the producer's Java class.
- Consumer: `ErrorHandlingDeserializer` → `JacksonJsonDeserializer` with `trusted.packages` and `value.default.type`.
- The event is sent only after the transaction commits (AFTER_COMMIT). The tradeoff: if the process crashes between the commit and the send, the event is lost. A transactional outbox would close that gap (slide 13), but it is not part of the checklist.

### Poison-message demo

```bash
docker compose exec kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 \
  --topic roombook.booking-confirmed --property parse.key=true --property key.separator=:
poison:{not json
# application log:
# ERROR DeadLetterListener : DEAD LETTER key=poison partition=0 offset=0 exception=…DeserializationException message=failed to deserialize value={not json
```

An event with `"schemaVersion": 99` also goes to the DLT, immediately and without retries.

To read the DLT directly: `docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic roombook.booking-confirmed.DLT --from-beginning --property print.key=true`

## Resilient outbound client (timetable)

The Practice 6 setup is still in place: an HTTP interface `TimetableClient` with connect and read timeouts from `roombook.timetable.*`. On top of it, `TimetableAdapter.blockedSlots` now has:

```java
@Retry(name = "timetable", fallbackMethod = "unavailable")   // outer: 3 attempts, 200 ms, only ResourceAccessException / 5xx
@CircuitBreaker(name = "timetable")                         // inner: window 10, ≥5 calls, 50% → OPEN for 10 s
```

The fallback is declared on `@Retry` on purpose. If it were on the inner breaker, the retry would never see a failure. When the breaker is OPEN, `CallNotPermittedException` is not retried and goes straight to the fallback (`source: "fallback"`).

`TimetableResilienceIT` runs a real HTTP stub inside the Spring context and checks:
- healthy → 1 call
- 503 → exactly 3 attempts, then the fallback
- read timeout → fallback
- after repeated failures the breaker is `OPEN` and the next call never reaches the server

## Aspects + bounded cache

- `aop/ExecutionTimeAspect` and `aop/LoggingAspect` come from Practice 5 and cover the whole service layer.
- `audit/@Audited` + `AuditAspect` (`@AfterReturning` / `@AfterThrowing`, slide 25 of week 9) write `AUDIT action=BOOKING_CREATED target=102 outcome=SUCCESS` to the `audit` logger. The annotated methods are `RoomService.create/update/delete` and `BookRoomService.book/changeStatus/delete`.
- Cache: Caffeine `maximumSize=500, expireAfterWrite=10m` on `rooms` (`@Cacheable` / `@CachePut` / `@CacheEvict`).

## Tests added in SIS 3

| Class | What it checks |
|---|---|
| `BookingEventsKafkaIT` | a POST publishes to Kafka with key = bookingId and no `__TypeId__` header; the consumer calls the notifier; a duplicate `eventId` is processed once; malformed JSON → DLT with the exception headers; `schemaVersion 99` → DLT |
| `BookingConfirmedListenerTest` | first delivery → notify; duplicate → skip; unknown version → exception |
| `TimetableResilienceIT` | retry count, timeout, breaker OPEN |
| `AuditAspectTest` | SUCCESS / FAILED entries, methods without the annotation are ignored |
| `BookRoomServiceTest` | `publishEvent(BookingConfirmed)` with the correct id, room, time and version; nothing is published on a conflict |

Testcontainers: PostgreSQL and Kafka (`apache/kafka-native`) are shared singletons across all test contexts. Kafka runs as a `GenericContainer` in KRaft mode on a pre-selected port, because `KafkaContainer` from Testcontainers 2.0.5 does not start under Docker Desktop 29. JaCoCo: 93% instructions / 69% branches.

---

## Swagger UI / OpenAPI (from Practice 6)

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
- A booking can last at most 12 hours (`400 business-rule`).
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

`./mvnw clean verify` runs 92 tests (Practice 6).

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
