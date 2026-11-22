package kz.kbtu.roombook.aop;

import kz.kbtu.roombook.config.RoomBookProperties;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ExecutionTimeAspect {

    private static final Logger log = LoggerFactory.getLogger("timing");

    private final long slowThresholdMs;

    public ExecutionTimeAspect(RoomBookProperties props) {
        this.slowThresholdMs = props.slowThresholdMs();
    }

    @Around("kz.kbtu.roombook.aop.Pointcuts.serviceLayer()")
    public Object time(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.nanoTime();
        try {
            return pjp.proceed();
        } finally {
            long ms = (System.nanoTime() - start) / 1_000_000;
            String method = pjp.getSignature().toShortString();
            if (ms >= slowThresholdMs) {
                log.warn("SLOW {} took {} ms (threshold {} ms)", method, ms, slowThresholdMs);
            } else {
                log.info("{} took {} ms", method, ms);
            }
        }
    }
}
