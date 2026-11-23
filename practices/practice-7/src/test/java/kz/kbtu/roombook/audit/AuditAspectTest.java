package kz.kbtu.roombook.audit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(OutputCaptureExtension.class)
class AuditAspectTest {

    public static class Target {

        @Audited(action = "ROOM_DELETED")
        public void delete(long id) {
        }

        @Audited(action = "ROOM_RENAMED")
        public String rename(long id, String name) {
            throw new IllegalStateException("nope");
        }

        public void notAudited(long id) {
        }
    }

    private Target advised() {
        var factory = new AspectJProxyFactory(new Target());
        factory.setProxyTargetClass(true);
        factory.addAspect(new AuditAspect());
        return factory.getProxy();
    }

    @Test
    void recordsSuccessfulAuditedCall(CapturedOutput out) {
        advised().delete(42L);

        assertThat(out).contains("AUDIT action=ROOM_DELETED target=42 outcome=SUCCESS");
    }

    @Test
    void recordsFailedAuditedCall(CapturedOutput out) {
        assertThatThrownBy(() -> advised().rename(7L, "x")).isInstanceOf(IllegalStateException.class);

        assertThat(out).contains("AUDIT action=ROOM_RENAMED target=7 outcome=FAILED IllegalStateException");
    }

    @Test
    void ignoresMethodsWithoutAnnotation(CapturedOutput out) {
        advised().notAudited(1L);

        assertThat(out).doesNotContain("AUDIT");
    }
}
