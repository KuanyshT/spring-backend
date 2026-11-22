package kz.kbtu.roombook.aop;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;

@Aspect
public class Pointcuts {

    @Pointcut("execution(public * kz.kbtu.roombook..app..*(..))")
    public void serviceLayer() {
    }
}
