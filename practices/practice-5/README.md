# RoomBook — Practice 5: aspects and caching

Practice 5 adds two aspects around the service layer, logging and execution time. It also caches one read-heavy endpoint, `GET /api/v1/rooms/{id}`. Everything else is the same as SIS 2 (description below).

## Aspects (`aop/`)

| Class | Advice | What it does |
|---|---|---|
| `Pointcuts` | `@Pointcut("execution(public * kz.kbtu.roombook..app..*(..))")` | `serviceLayer()` covers every public method of every `app` service |
| `ExecutionTimeAspect` | `@Around`, `@Order(HIGHEST_PRECEDENCE)` | `System.nanoTime()` inside `try/finally`, so the time is logged on failures too and the exception is rethrown unchanged. Logs `INFO timing : RoomService.get(..) took 3 ms`. If a call takes ≥ `roombook.slow-threshold-ms` (500), it logs `WARN SLOW …` instead |
| `LoggingAspect` | `@Before` + `@AfterThrowing` | `DEBUG -> BookRoomService.book(..)` on entry; on an exception, `WARN … failed: BookingConflictException` |

Arguments are deliberately not logged, because they can contain personal data (slide 24). `ExecutionTimeAspectTest.doesNotLogArguments` checks this.

Spring AOP works through a CGLIB proxy, so only calls that come in through the bean are advised. A `this.method()` call inside a service is not intercepted (slide 21).

## Caching

- `CacheConfig` has `@EnableCaching`. The provider is Caffeine, which is bounded: `maximumSize=500,expireAfterWrite=10m`. The default ConcurrentMap cache would be unbounded.
- `RoomService.get(id)` uses `@Cacheable("rooms", key = "#id")`, `update` uses `@CachePut`, and `delete` uses `@CacheEvict`.
- The cache holds the immutable `RoomView` record, not a JPA entity (slide 26).

```bash
docker compose up -d && DB_PASSWORD=roombook ./mvnw spring-boot:run
curl localhost:8080/api/v1/rooms/2; curl localhost:8080/api/v1/rooms/2
# The log shows a single select; the second "RoomService.get(..) took 0 ms" is a cache hit
```

## Tests added

- `ExecutionTimeAspectTest` runs without Spring: the aspects are applied through `AspectJProxyFactory`. It checks the time is logged, the SLOW warning, that errors are rethrown, and that arguments are not logged.
- `RoomCacheIT` uses a `@SpringBootTest` context, PostgreSQL and `@MockitoSpyBean RoomRepository`. It checks that a second `get` does not reach the repository, that `update` refreshes the cached value, that `delete` evicts it, and that `CaffeineCacheManager` is in use.

`./mvnw clean verify` runs 79 tests.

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
