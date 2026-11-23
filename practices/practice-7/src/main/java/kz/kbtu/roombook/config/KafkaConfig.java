package kz.kbtu.roombook.config;

import kz.kbtu.roombook.booking.domain.BookingConfirmed;
import kz.kbtu.roombook.notify.UnsupportedEventException;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.Map;

@Configuration
public class KafkaConfig {

    public static final String BOOKING_CONFIRMED = "roombook.booking-confirmed";
    public static final String BOOKING_CONFIRMED_DLT = BOOKING_CONFIRMED + ".DLT";

    @Bean
    NewTopic bookingConfirmedTopic() {
        return TopicBuilder.name(BOOKING_CONFIRMED).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic bookingConfirmedDltTopic() {
        return TopicBuilder.name(BOOKING_CONFIRMED_DLT).partitions(3).replicas(1).build();
    }

    @Bean
    DefaultErrorHandler errorHandler(ProducerFactory<?, ?> producerFactory) {
        var json = new JacksonJsonSerializer<>();
        var keys = new DelegatingByTypeSerializer(Map.of(String.class, new StringSerializer(), byte[].class, new ByteArraySerializer()));
        var values = new DelegatingByTypeSerializer(Map.of(byte[].class, new ByteArraySerializer(), BookingConfirmed.class, json));
        var dltTemplate = new KafkaTemplate<Object, Object>(
                new DefaultKafkaProducerFactory<>(producerFactory.getConfigurationProperties(), keys, values));
        var recoverer = new DeadLetterPublishingRecoverer(dltTemplate,
                (record, ex) -> new TopicPartition(BOOKING_CONFIRMED_DLT, record.partition()));
        var handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2));
        handler.addNotRetryableExceptions(UnsupportedEventException.class);
        return handler;
    }
}
