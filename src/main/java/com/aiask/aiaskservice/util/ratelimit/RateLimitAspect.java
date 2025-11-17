package com.aiask.aiaskservice.util.ratelimit;

import com.aiask.aiaskservice.exception.RateLimitExceededException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;

import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;

import java.lang.reflect.Method;
import java.util.List;          // ★
import java.util.ArrayList;     // ★
import java.util.Arrays;        // ★

import com.aiask.aiaskservice.exception.RateLimitExceededException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.aspectj.lang.ProceedingJoinPoint;               // ★
import org.aspectj.lang.annotation.Around;                // ★
import org.aspectj.lang.annotation.Aspect;                // ★
import org.aspectj.lang.reflect.MethodSignature;          // ★

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;

import org.springframework.context.annotation.Profile;


@Aspect
@Component
@Profile("!perf")
public class RateLimitAspect {

    private final RedisSlidingWindowRateLimiter limiter;

    public RateLimitAspect(RedisSlidingWindowRateLimiter limiter) { this.limiter = limiter; }


    // 拦截所有 controller 方法，然后只对带 @RateLimit 的方法处理
//    @Around("execution(* com.aiask.aiaskservice.controller..*(..))")
//    public Object around(org.aspectj.lang.ProceedingJoinPoint pjp) throws Throwable {
//        Method method = ((org.aspectj.lang.reflect.MethodSignature) pjp.getSignature()).getMethod();
//        RateLimit rl = method.getAnnotation(RateLimit.class);
//        if (rl == null) {
//            return pjp.proceed(); // 没有注解直接放行
//        }
//
//        // 调试日志（确认切面命中）
//        System.out.println("[RateLimitAspect] intercepted: " +
//                method.getDeclaringClass().getSimpleName() + "." + method.getName());
//
//        String dimension = (rl.scope() == Scope.USER) ? getUsernameOrAnon() : getClientIp();
//        String key = "rl:sw:" + rl.name() + ":" + dimension;
//
//        var d = limiter.decide(key, rl.limit(), rl.windowSeconds());
//
//        var resp = currentResponse();
//        if (resp != null) {
//            resp.setHeader("X-RateLimit-Limit", String.valueOf(d.limit));
//            resp.setHeader("X-RateLimit-Remaining", String.valueOf(d.remaining));
//            resp.setHeader("X-RateLimit-Reset", String.valueOf(Math.max(0, d.resetMs / 1000)));
//        }
//
//        if (!d.allowed) {
//            throw new com.aiask.aiaskservice.exception.RateLimitExceededException(
//                    "Too many requests, please try again later.");
//        }
//        return pjp.proceed();
//    }

    @Around("execution(* com.aiask.aiaskservice.controller..*(..))")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        Method method = ((MethodSignature) pjp.getSignature()).getMethod();

        // 兼容：单条 或 多条（容器）
        List<RateLimit> rules = new ArrayList<>();                 // ★ 泛型
        RateLimit single = method.getAnnotation(RateLimit.class);
        if (single != null) rules.add(single);

        RateLimits multi = method.getAnnotation(RateLimits.class);
        if (multi != null) rules.addAll(Arrays.asList(multi.value()));   // ★ Arrays

        if (rules.isEmpty()) {
            return pjp.proceed();
        }

        HttpServletResponse resp = currentResponse();
        for (RateLimit rl : rules) {
            String dimension = (rl.scope() == Scope.USER) ? getUsernameOrAnon() : getClientIp();
            String key = "rl:sw:" + rl.name() + ":" + dimension;
            var d = limiter.decide(key, rl.limit(), rl.windowSeconds());

            if (resp != null) {
                resp.setHeader("X-RateLimit-Limit", String.valueOf(d.limit));
                resp.setHeader("X-RateLimit-Remaining", String.valueOf(d.remaining));
                resp.setHeader("X-RateLimit-Reset", String.valueOf(Math.max(0, d.resetMs / 1000)));
            }
            if (!d.allowed) {
                throw new com.aiask.aiaskservice.exception.RateLimitExceededException(
                        "Too many requests, please try again later."
                );
            }
        }
        return pjp.proceed();
    }




    // —— 辅助方法保持不变 ——
    private String getUsernameOrAnon() {
        var a = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return (a != null && a.isAuthenticated() && a.getPrincipal() != null) ? a.getName() : "ANON";
    }
    private String getClientIp() {
        var attrs = (org.springframework.web.context.request.ServletRequestAttributes)
                org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
        var req = attrs != null ? attrs.getRequest() : null;
        if (req == null) return "UNKNOWN";
        String ip = req.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) ip = req.getRemoteAddr();
        int i = ip.indexOf(',');
        return i > 0 ? ip.substring(0, i).trim() : ip;
    }
    private jakarta.servlet.http.HttpServletResponse currentResponse() {
        var attrs = (org.springframework.web.context.request.ServletRequestAttributes)
                org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
        return attrs == null ? null : attrs.getResponse();
    }
}
