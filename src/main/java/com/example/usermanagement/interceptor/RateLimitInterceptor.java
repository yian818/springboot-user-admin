package com.example.usermanagement.interceptor;

import com.example.usermanagement.annotation.RateLimit;
import com.example.usermanagement.context.UserContext;
import com.example.usermanagement.exception.RateLimitException;
import com.example.usermanagement.service.RateLimitService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.lang.reflect.Method;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(RateLimitInterceptor.class);

    @Autowired
    private RateLimitService rateLimitService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String requestId = UserContext.getRequestId();

        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        HandlerMethod handlerMethod = (HandlerMethod) handler;
        Method method = handlerMethod.getMethod();
        Class<?> clazz = method.getDeclaringClass();

        RateLimit rateLimit = getRateLimitAnnotation(method, clazz);
        if (rateLimit == null) {
            return true;
        }

        String ip = getClientIp(request);
        Long userId = getCurrentUserId();
        String requestUri = request.getRequestURI();

        String key = rateLimitService.generateKey(rateLimit.type(), ip, userId, requestUri);
        int limitCount = rateLimit.value();
        int timeWindow = rateLimit.timeWindow();

        logger.info("【限流检查-{}】URI: {}, IP: {}, UserId: {}, 限制: {}次/{}秒",
                requestId, requestUri, ip, userId, limitCount, timeWindow);

        boolean allowed = rateLimitService.tryAcquire(key, limitCount, timeWindow);
        if (!allowed) {
            logger.warn("【限流拦截-{}】请求被拒绝 - URI: {}, IP: {}, UserId: {}",
                    requestId, requestUri, ip, userId);
            throw new RateLimitException(rateLimit.message());
        }

        logger.info("【限流检查-{}】通过", requestId);
        return true;
    }

    private RateLimit getRateLimitAnnotation(Method method, Class<?> clazz) {
        if (method.isAnnotationPresent(RateLimit.class)) {
            return method.getAnnotation(RateLimit.class);
        }
        if (clazz.isAnnotationPresent(RateLimit.class)) {
            return clazz.getAnnotation(RateLimit.class);
        }
        return null;
    }

    private Long getCurrentUserId() {
        UserContext.CurrentUser currentUser = UserContext.getCurrentUser();
        if (currentUser != null) {
            return currentUser.getUserId();
        }
        return null;
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}