package kz.kbtu.roombook.room.app;

import kz.kbtu.roombook.TestcontainersConfiguration;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.room.infra.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class RoomCacheIT {

    @Autowired
    JdbcClient jdbc;

    @Autowired
    RoomService rooms;
    @Autowired
    CacheManager cacheManager;
    @MockitoSpyBean
    RoomRepository repo;

    @AfterEach
    void cleanUp() {
        jdbc.sql("DELETE FROM bookings").update();
        jdbc.sql("DELETE FROM rooms WHERE id > 5").update();
        jdbc.sql("DELETE FROM processed_events").update();
    }

    @BeforeEach
    void clear() {
        cacheManager.getCache("rooms").clear();
        clearInvocations(repo);
    }

    @Test
    void cacheIsCaffeine() {
        assertThat(cacheManager).isInstanceOf(CaffeineCacheManager.class);
    }

    @Test
    void secondReadIsServedFromCache() {
        var first = rooms.get(2L);
        var second = rooms.get(2L);

        assertThat(second).isEqualTo(first);
        verify(repo, times(1)).findById(2L);
    }

    @Test
    void updateRefreshesCachedValue() {
        var created = rooms.create(new RoomCommand("Cache", "1", 10));
        rooms.get(created.id());

        rooms.update(created.id(), new RoomCommand("Cache", "1", 77));

        assertThat(rooms.get(created.id()).capacity()).isEqualTo(77);
    }

    @Test
    void deleteEvicts() {
        var created = rooms.create(new RoomCommand("Cache", "2", 10));
        rooms.get(created.id());

        rooms.delete(created.id());

        assertThatThrownBy(() -> rooms.get(created.id())).isInstanceOf(NotFoundException.class);
    }

    @Test
    void timingAspectIsWiredIntoTheContext(CapturedOutput out) {
        rooms.get(1L);

        assertThat(out).contains("RoomService.get(..) took");
    }
}
