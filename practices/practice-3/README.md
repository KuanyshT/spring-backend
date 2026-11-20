# RoomBook — Practice 3: IoC and DI

Practice 3 asks for two things. Every class in the service layer receives its dependencies through the constructor, and the app has one conditional bean.

## Bean graph

```
BookingController ──▶ BookingService ──▶ RoomRepository (InMemoryRoomRepository, @Repository)
                                     ├─▶ BookingNotifier ──▶ List<NotificationSender> + Map<String, NotificationSender>
                                     └─▶ Clock (@Bean in InfrastructureConfig, Asia/Almaty)
NotificationSender: EmailNotificationSender  @Component("email") @Primary
                    TelegramNotificationSender @Component("telegram") @ConditionalOnProperty
```

- Every bean is wired through its constructor and all fields are `private final`. No class uses `@Autowired`.
- `BookingServiceTest` runs without Spring. It builds the service with `new` and passes in a fake sender and a fixed `Clock`.

## Conditional bean

`TelegramNotificationSender` is created only when `roombook.notify.telegram.enabled=true`.

| How it starts | Telegram |
|---|---|
| `dev` profile (the default) | on, set in `application-dev.yml` |
| `test` profile | off, the default from `application.yml` |
| `--roombook.notify.telegram.enabled=false` | off |
| `ROOMBOOK_NOTIFY_TELEGRAM_ENABLED=true` (env) | on |

```bash
./mvnw clean verify
java -jar target/roombook-0.0.1-SNAPSHOT.jar                                # dev, 8080: EMAIL + TELEGRAM
java -jar target/roombook-0.0.1-SNAPSHOT.jar --spring.profiles.active=test  # test, 8081: EMAIL only
curl -X POST localhost:8080/api/v1/bookings -H 'Content-Type: application/json' \
     -d '{"roomCode":"A-301","attendees":5}'
```

The log shows a `EMAIL: …` / `TELEGRAM to …: …` line for each sender that is active.

`TelegramConditionTest` uses `ApplicationContextRunner` to check that the bean exists when the property is on and is skipped when it is off or missing.

## Self-check (slide 29)

- `grep -rn "@Autowired" src/main` finds nothing.
- Every service can be unit-tested with `new`.
- No service field changes after start-up, so singletons are stateless.
- The app starts with both the `dev` and `test` profiles.
