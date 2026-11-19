# RoomBook — SIS 1: REST API

This is the REST API for RoomBook, the KBTU room-booking service. It covers CRUD for rooms and bookings, DTOs with Bean Validation, a single error format (ProblemDetail, RFC 9457), correct status codes, Maven profiles, and an HTTP-client collection. In this version the data is kept in memory. PostgreSQL arrives in Practice 4.

## Run

```bash
./mvnw clean verify                                                          # 31 tests
java -jar target/roombook-0.0.1-SNAPSHOT.jar                                 # dev profile, port 8080
java -jar target/roombook-0.0.1-SNAPSHOT.jar --spring.profiles.active=test   # test profile, port 8081
```

At startup three rooms are seeded: `1 Main-501 (40)`, `2 Main-502 (60)`, `3 Tole bi-105 (12)`.

## Endpoints (`/api/v1`)

| Method | Path | Success | Errors |
|---|---|---|---|
| GET | `/rooms?building=&minCapacity=` | 200 | 400 |
| GET | `/rooms/{id}` | 200 | 400 (`abc`, `-1`), 404 |
| POST | `/rooms` | 201 + `Location` | 400, 409 (duplicate), 415 |
| PUT | `/rooms/{id}` | 200 | 400, 404, 409 |
| DELETE | `/rooms/{id}` | 204 | 404, 409 (the room still has bookings) |
| GET | `/rooms/{id}/bookings` | 200 | 404 |
| GET | `/bookings` | 200 | |
| GET | `/bookings/{id}` | 200 | 404 |
| POST | `/bookings` | 201 + `Location` | 400 (validation, end ≤ start, capacity), 404 (room), 409 (overlap) |
| PATCH | `/bookings/{id}` `{"status":"CANCELLED"}` | 200 | 400, 404, 409 |
| DELETE | `/bookings/{id}` | 204 | 404 |

Rules:
- An overlapping booking is rejected only when the other booking is `CONFIRMED`.
- Adjacent slots are allowed. For example, 10–11 and 11–12 do not conflict.
- A `CANCELLED` booking frees its slot.

## Error format

`ApiExceptionHandler` (`@RestControllerAdvice extends ResponseEntityExceptionHandler`) returns `application/problem+json` for every failure:

```json
{
  "type": "https://roombook.kbtu.kz/errors/validation",
  "title": "Invalid request",
  "status": 400,
  "detail": "2 field(s) are invalid",
  "instance": "/api/v1/rooms",
  "errors": [
    {"field": "building", "message": "must not be blank"},
    {"field": "capacity", "message": "must be greater than or equal to 1"}
  ]
}
```

| Exception | Status | `type` |
|---|---|---|
| `MethodArgumentNotValidException`, `HandlerMethodValidationException` | 400 | `validation` |
| `BusinessRuleException` (attendees > capacity) | 400 | `business-rule` |
| malformed JSON, wrong type, unknown enum value | 400 | (Spring default) |
| `NotFoundException` | 404 | `not-found` |
| `BookingConflictException` (+ `conflictingBookingId`) | 409 | `booking-conflict` |
| `DuplicateRoomException`, `RoomInUseException` | 409 | `conflict` |
| any other exception | 500 | `internal`. The response does not include the message; it is logged instead. |

## HTTP-client collection

`http/roombook.http` and `http/http-client.env.json` are for the IntelliJ HTTP Client. Pick the `dev` or `test` environment and run the requests from top to bottom. The collection covers every endpoint, with both success and error cases, and passes `roomId`/`bookingId` between requests.

## Structure

```
kz.kbtu.roombook
├── web/          RoomController, BookingController, ApiExceptionHandler, dto/ (request/response records)
├── room/         Room, RoomRepository, InMemoryRoomRepository, RoomService
├── booking/      Booking, TimeSlot, BookingStatus, BookingRepository, InMemoryBookingRepository, BookingService
├── validation/   @ValidTimeRange + TimeRangeValidator
├── notify/       NotificationSender, Email (@Primary), Telegram (@ConditionalOnProperty), BookingNotifier
├── common/       domain exceptions
└── config/       RoomBookProperties, InfrastructureConfig (Clock)
```

Practice 3 still applies here: all wiring is constructor injection, and the Telegram sender is only created when `roombook.notify.telegram.enabled=true`.
