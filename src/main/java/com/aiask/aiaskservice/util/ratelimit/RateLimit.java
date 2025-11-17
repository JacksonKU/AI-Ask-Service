package com.aiask.aiaskservice.util.ratelimit;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
//@Repeatable(RateLimits.class)  // <<< 关键
public @interface RateLimit {
    String name();
    long limit();
    long windowSeconds();
    Scope scope() default Scope.USER;
    String key() default "";
}
