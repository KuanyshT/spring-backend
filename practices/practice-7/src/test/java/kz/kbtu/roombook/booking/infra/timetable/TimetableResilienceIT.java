package kz.kbtu.roombook.booking.infra.timetable;

import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import kz.kbtu.roombook.TestcontainersConfiguration;
import kz.kbtu.roombook.booking.domain.RoomRef;
import kz.kbtu.roombook.booking.domain.Timetable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "roombook.timetable.read-timeout=300ms",
        "resilience4j.circuitbreaker.instances.timetable.sliding-window-size=4",
        "resilience4j.circuitbreaker.instances.timetable.minimum-number-of-calls=4",
        "resilience4j.retry.instances.timetable.wait-duration=10ms"})
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class TimetableResilienceIT {

    private static final RoomRef ROOM = new RoomRef(1L, "Main", "501", 40);
    private static final LocalDate DATE = LocalDate.of(2026, 12, 1);
    private static final AtomicInteger hits = new AtomicInteger();
    private static volatile int status = 200;
    private static volatile long delayMs = 0;
    private static final HttpServer server = start();

    @Autowired
    Timetable timetable;
    @Autowired
    CircuitBreakerRegistry breakers;

    private static HttpServer start() {
        try {
            var s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            s.createContext("/api/rooms", exchange -> {
                hits.incrementAndGet();
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                byte[] body = (status == 200 ? "[{\"subject\":\"Algorithms\",\"from\":\"09:00\",\"to\":\"09:50\"}]" : "{}")
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            s.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
            s.start();
            return s;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @DynamicPropertySource
    static void timetableUrl(DynamicPropertyRegistry registry) {
        registry.add("roombook.timetable.base-url", () -> "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        server.stop(0);
    }

    @BeforeEach
    void reset() {
        breakers.circuitBreaker("timetable").reset();
        hits.set(0);
        status = 200;
        delayMs = 0;
    }

    @Test
    void returnsLiveDataWhenRemoteIsHealthy() {
        var result = timetable.blockedSlots(ROOM, DATE);

        assertThat(result.fromFallback()).isFalse();
        assertThat(result.slots()).hasSize(1);
        assertThat(hits).hasValue(1);
    }

    @Test
    void retriesServerErrorsThreeTimesThenFallsBack() {
        status = 503;

        var result = timetable.blockedSlots(ROOM, DATE);

        assertThat(result.fromFallback()).isTrue();
        assertThat(hits).hasValue(3);
    }

    @Test
    void readTimeoutFallsBack() {
        delayMs = 1000;

        assertThat(timetable.blockedSlots(ROOM, DATE).fromFallback()).isTrue();
    }

    @Test
    void breakerOpensAfterRepeatedFailuresAndStopsCallingRemote() {
        status = 503;
        timetable.blockedSlots(ROOM, DATE);
        timetable.blockedSlots(ROOM, DATE);

        assertThat(breakers.circuitBreaker("timetable").getState()).isEqualTo(CircuitBreaker.State.OPEN);

        int before = hits.get();
        assertThat(timetable.blockedSlots(ROOM, DATE).fromFallback()).isTrue();
        assertThat(hits.get()).isEqualTo(before);
    }
}
