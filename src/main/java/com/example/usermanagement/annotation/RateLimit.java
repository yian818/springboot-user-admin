package com.example.usermanagement.annotation;

import java.lang.annotation.*;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

    int value() default 10;

    int timeWindow() default 60;

    LimitType type() default LimitType.IP;

    String message() default "请求过于频繁，请稍后再试";

    enum LimitType {
        IP,
        USER,
        DEFAULT
    }
}