# RoomBook — SIS 2: layered architecture and tests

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
