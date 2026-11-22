package kz.kbtu.roombook.aop;

import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.config.RoomBookProperties;
import kz.kbtu.roombook.room.app.RoomService;
import kz.kbtu.roombook.room.infra.RoomEntity;
import kz.kbtu.roombook.room.infra.RoomRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
class ExecutionTimeAspectTest {

    private final RoomRepository repo = mock(RoomRepository.class);

    private RoomService advised(long slowThresholdMs) {
        var factory = new AspectJProxyFactory(new RoomService(repo));
        factory.setProxyTargetClass(true);
        factory.addAspect(new ExecutionTimeAspect(new RoomBookProperties(20, slowThresholdMs)));
        factory.addAspect(new LoggingAspect());
        return factory.getProxy();
    }

    private static RoomEntity room() {
        var r = new RoomEntity("Main", "501", 40);
        ReflectionTestUtils.setField(r, "id", 1L);
        return r;
    }

    @Test
    void logsExecutionTimeForServiceCall(CapturedOutput out) {
        when(repo.findById(1L)).thenReturn(Optional.of(room()));

        var view = advised(500).get(1L);

        assertThat(view.number()).isEqualTo("501");
        assertThat(out).contains("RoomService.get(..) took").doesNotContain("SLOW");
    }

    @Test
    void logsTimeAndRethrowsWhenServiceFails(CapturedOutput out) {
        when(repo.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> advised(500).get(9L)).isInstanceOf(NotFoundException.class);

        assertThat(out).contains("RoomService.get(..) took")
                .contains("RoomService.get(..) failed: NotFoundException");
    }

    @Test
    void warnsWhenCallIsSlowerThanThreshold(CapturedOutput out) {
        when(repo.findById(1L)).thenReturn(Optional.of(room()));

        advised(0).get(1L);

        assertThat(out).contains("SLOW RoomService.get(..)");
    }

    @Test
    void doesNotLogArguments(CapturedOutput out) {
        when(repo.findByBuildingIgnoreCaseAndNumberIgnoreCase("Secret", "007")).thenReturn(Optional.empty());
        when(repo.save(org.mockito.ArgumentMatchers.any())).thenReturn(room());

        advised(500).create(new kz.kbtu.roombook.room.app.RoomCommand("Secret", "007", 5));

        assertThat(out).contains("RoomService.create(..)").doesNotContain("Secret");
    }
}
