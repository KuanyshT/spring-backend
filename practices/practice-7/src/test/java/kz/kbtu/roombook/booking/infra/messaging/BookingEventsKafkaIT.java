package kz.kbtu.roombook.booking.infra.messaging;

import kz.kbtu.roombook.TestcontainersConfiguration;
import kz.kbtu.roombook.booking.app.BookRoomCommand;
import kz.kbtu.roombook.booking.app.BookRoomService;
import kz.kbtu.roombook.booking.domain.BookingConfirmed;
import kz.kbtu.roombook.booking.domain.TimeSlot;
import kz.kbtu.roombook.notify.BookingNotifier;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.kafka.autoconfigure.KafkaConnectionDetails;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static kz.kbtu.roombook.config.KafkaConfig.BOOKING_CONFIRMED;
import static kz.kbtu.roombook.config.KafkaConfig.BOOKING_CONFIRMED_DLT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class BookingEventsKafkaIT {

    @Autowired
    JdbcClient jdbc;

    @Autowired
    BookRoomService bookRoom;
    @Autowired
    KafkaTemplate<String, BookingConfirmed> kafka;
    @MockitoSpyBean
    BookingNotifier notifier;
    @Autowired
    KafkaConnectionDetails connection;

    @AfterEach
    void cleanUp() {
        jdbc.sql("DELETE FROM bookings").update();
        jdbc.sql("DELETE FROM rooms WHERE id > 5").update();
        jdbc.sql("DELETE FROM processed_events").update();
    }

    private ConsumerRecord<String, String> readUntilKey(String topic, String key) {
        var props = Map.<String, Object>of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, String.join(",", connection.getBootstrapServers()),
                ConsumerConfig.GROUP_ID_CONFIG, "it-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        try (var consumer = new KafkaConsumer<>(props, new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of(topic));
            var records = new ArrayList<ConsumerRecord<String, String>>();
            await().atMost(Duration.ofSeconds(30)).until(() -> {
                consumer.poll(Duration.ofMillis(500)).forEach(records::add);
                return records.stream().anyMatch(r -> key.equals(r.key()));
            });
            return records.stream().filter(r -> key.equals(r.key())).findFirst().orElseThrow();
        }
    }

    private static BookingConfirmed event(int schemaVersion, String purpose) {
        return new BookingConfirmed(UUID.randomUUID(), Instant.now(), schemaVersion, 9000L + schemaVersion, 1L, "Main-501",
                "student@kbtu.kz", purpose, LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(1).plusHours(1), 5);
    }

    @Test
    void bookingPublishesEventKeyedByBookingIdAndIsConsumed() {
        var day = LocalDateTime.now().plusDays(20).withHour(8).withMinute(0).withSecond(0).withNano(0);
        var booking = bookRoom.book(new BookRoomCommand(2L, "student@kbtu.kz", "Kafka IT", new TimeSlot(day, day.plusHours(1)), 3));

        var mine = readUntilKey(BOOKING_CONFIRMED, String.valueOf(booking.getId()));
        assertThat(mine.value()).contains("\"eventId\"").contains("\"schemaVersion\":1").contains("\"roomLabel\":\"Main-502\"");
        assertThat(mine.headers().lastHeader("__TypeId__")).isNull();

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                verify(notifier).confirmed(argThat(e -> e.bookingId() == booking.getId())));
    }

    @Test
    void duplicateDeliveryIsProcessedOnce() {
        var e = event(1, "duplicate");
        kafka.send(BOOKING_CONFIRMED, String.valueOf(e.bookingId()), e).join();
        kafka.send(BOOKING_CONFIRMED, String.valueOf(e.bookingId()), e).join();

        await().pollDelay(Duration.ofSeconds(3)).atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                verify(notifier, times(1)).confirmed(argThat(x -> x.eventId().equals(e.eventId()))));
    }

    @Test
    void malformedJsonGoesToDeadLetterTopic() {
        try (var producer = new KafkaProducer<>(Map.<String, Object>of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, String.join(",", connection.getBootstrapServers())),
                new StringSerializer(), new StringSerializer())) {
            producer.send(new ProducerRecord<>(BOOKING_CONFIRMED, "poison-json", "{not json")).get();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }

        var dead = readUntilKey(BOOKING_CONFIRMED_DLT, "poison-json");
        assertThat(dead.value()).isEqualTo("{not json");
        assertThat(dead.headers().lastHeader("kafka_dlt-exception-fqcn")).isNotNull();
    }

    @Test
    void unsupportedSchemaVersionGoesToDeadLetterTopic() {
        var e = event(99, "future version");
        kafka.send(BOOKING_CONFIRMED, "poison-version", e).join();

        var dead = readUntilKey(BOOKING_CONFIRMED_DLT, "poison-version");
        assertThat(dead.value()).contains("\"schemaVersion\":99");
    }
}
