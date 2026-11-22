package kz.kbtu.roombook.booking.infra.timetable;

import com.sun.net.httpserver.HttpServer;
import kz.kbtu.roombook.booking.domain.BlockedSlots;
import kz.kbtu.roombook.booking.domain.RoomRef;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class TimetableAdapterTest {

    private static final RoomRef ROOM = new RoomRef(1L, "Main", "501", 40);
    private static final LocalDate DATE = LocalDate.of(2026, 12, 1);

    private HttpServer server;
    private final AtomicReference<String> lastQuery = new AtomicReference<>();

    @AfterEach
    void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private int serve(int status, String body, long delayMs) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/rooms", exchange -> {
            lastQuery.set(exchange.getRequestURI().toString());
            try {
                Thread.sleep(delayMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        return server.getAddress().getPort();
    }

    private static TimetableAdapter adapter(int port, Duration readTimeout) {
        var props = new TimetableProperties("http://127.0.0.1:" + port, Duration.ofMillis(500), readTimeout);
        var config = new TimetableClientConfig();
        var client = config.timetableClient(config.timetableRestClient(RestClient.builder(), props));
        return new TimetableAdapter(client);
    }

    @Test
    void mapsPairsToBlockedTime() throws IOException {
        int port = serve(200, "[{\"subject\":\"Algorithms\",\"from\":\"09:00\",\"to\":\"09:50\"}]", 0);

        BlockedSlots result = adapter(port, Duration.ofSeconds(2)).blockedSlots(ROOM, DATE);

        assertThat(result.fromFallback()).isFalse();
        assertThat(result.slots()).singleElement().satisfies(b -> {
            assertThat(b.reason()).isEqualTo("Algorithms");
            assertThat(b.slot().start()).isEqualTo(LocalDateTime.of(2026, 12, 1, 9, 0));
            assertThat(b.slot().end()).isEqualTo(LocalDateTime.of(2026, 12, 1, 9, 50));
        });
        assertThat(lastQuery.get()).isEqualTo("/api/rooms/Main/501/pairs?date=2026-12-01");
    }

    @Test
    void fallsBackWhenRemoteIsSlowerThanReadTimeout() throws IOException {
        int port = serve(200, "[]", 2000);
        long start = System.nanoTime();

        BlockedSlots result = adapter(port, Duration.ofMillis(300)).blockedSlots(ROOM, DATE);

        assertThat(result.fromFallback()).isTrue();
        assertThat(result.slots()).isEmpty();
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofMillis(1500));
    }

    @Test
    void fallsBackWhenRemoteIsStopped() throws IOException {
        int port = serve(200, "[]", 0);
        server.stop(0);
        server = null;

        assertThat(adapter(port, Duration.ofSeconds(1)).blockedSlots(ROOM, DATE).fromFallback()).isTrue();
    }

    @Test
    void fallsBackOnServerError() throws IOException {
        int port = serve(503, "{}", 0);

        assertThat(adapter(port, Duration.ofSeconds(1)).blockedSlots(ROOM, DATE).fromFallback()).isTrue();
    }
}
