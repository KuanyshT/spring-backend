package kz.kbtu.roombook.audit;

import kz.kbtu.roombook.booking.domain.Booking;
import kz.kbtu.roombook.room.app.RoomView;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class AuditAspect {

    private static final Logger log = LoggerFactory.getLogger("audit");

    @AfterReturning(pointcut = "@annotation(audited)", returning = "result")
    public void success(JoinPoint jp, Audited audited, Object result) {
        log.info("AUDIT action={} target={} outcome=SUCCESS", audited.action(), target(jp, result));
    }

    @AfterThrowing(pointcut = "@annotation(audited)", throwing = "ex")
    public void failure(JoinPoint jp, Audited audited, Exception ex) {
        log.info("AUDIT action={} target={} outcome=FAILED {}", audited.action(), target(jp, null), ex.getClass().getSimpleName());
    }

    private static String target(JoinPoint jp, Object result) {
        if (result instanceof Booking b) {
            return String.valueOf(b.getId());
        }
        if (result instanceof RoomView r) {
            return String.valueOf(r.id());
        }
        var args = jp.getArgs();
        return args.length > 0 && args[0] instanceof Number n ? n.toString() : "-";
    }
}
