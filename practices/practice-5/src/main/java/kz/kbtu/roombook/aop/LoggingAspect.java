package kz.kbtu.roombook.aop;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger("service");

    @Before("kz.kbtu.roombook.aop.Pointcuts.serviceLayer()")
    public void enter(JoinPoint jp) {
        log.debug("-> {}", jp.getSignature().toShortString());
    }

    @AfterThrowing(pointcut = "kz.kbtu.roombook.aop.Pointcuts.serviceLayer()", throwing = "ex")
    public void failed(JoinPoint jp, Exception ex) {
        log.warn("{} failed: {}", jp.getSignature().toShortString(), ex.getClass().getSimpleName());
    }
}
