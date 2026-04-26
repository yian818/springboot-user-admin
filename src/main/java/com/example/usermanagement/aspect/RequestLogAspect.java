package com.example.usermanagement.aspect;

import com.example.usermanagement.annotation.RequiresPermission;
import com.example.usermanagement.common.Result;
import com.example.usermanagement.context.UserContext;
import com.example.usermanagement.dao.AccessLogRepository;
import com.example.usermanagement.entity.AccessLog;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;

@Aspect
@Component
public class RequestLogAspect {

    private static final Logger logger = LoggerFactory.getLogger(RequestLogAspect.class);

    @Autowired
    private AccessLogRepository accessLogRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Around("execution(* com.example.usermanagement.controller..*.*(..))")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        String requestId = UserContext.getRequestId();
        AccessLog accessLog = new AccessLog();

        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                fillRequestInfo(accessLog, request);
            }

            fillMethodInfo(accessLog, joinPoint);
            fillUserInfo(accessLog);

            UserContext.CurrentUser currentUser = UserContext.getCurrentUser();
            String userId = currentUser != null ? String.valueOf(currentUser.getUserId()) : "null";
            String username = currentUser != null ? currentUser.getUsername() : "null";

            logger.info("【请求处理-{}】开始处理 - URL: {}, 方法: {}, 用户ID: {}, 用户名: {}",
                    requestId,
                    accessLog.getRequestUrl(),
                    accessLog.getRequestMethod(),
                    userId,
                    username);

            if (accessLog.getRequestBody() != null && !accessLog.getRequestBody().isEmpty()) {
                logger.info("【请求参数-{}】{}", requestId, 
                        accessLog.getRequestBody().length() > 500 ? 
                                accessLog.getRequestBody().substring(0, 500) + "..." : 
                                accessLog.getRequestBody());
            }

            Object result = joinPoint.proceed();
            long executionTime = System.currentTimeMillis() - startTime;
            accessLog.setExecutionTime(executionTime);

            fillResponseInfo(accessLog, result);

            logger.info("【请求完成-{}】URL: {}, 方法: {}, 耗时: {}ms, 状态: {}, 用户: {}",
                    requestId,
                    accessLog.getRequestUrl(),
                    accessLog.getRequestMethod(),
                    accessLog.getExecutionTime(),
                    accessLog.getResponseStatus(),
                    username);

            return result;

        } catch (Throwable throwable) {
            long executionTime = System.currentTimeMillis() - startTime;
            accessLog.setExecutionTime(executionTime);
            accessLog.setResponseStatus(500);
            accessLog.setResponseBody("异常: " + throwable.getMessage());

            logger.error("【请求异常-{}】URL: {}, 方法: {}, 耗时: {}ms, 异常类型: {}, 异常消息: {}",
                    requestId,
                    accessLog.getRequestUrl(),
                    accessLog.getRequestMethod(),
                    accessLog.getExecutionTime(),
                    throwable.getClass().getSimpleName(),
                    throwable.getMessage(), throwable);

            throw throwable;
        } finally {
            try {
                accessLogRepository.save(accessLog);
                logger.debug("【日志保存-{}】访问日志已保存到数据库", requestId);
            } catch (Exception e) {
                logger.error("【日志保存失败-{}】保存访问日志失败: {}", requestId, e.getMessage());
            }
        }
    }

    private void fillRequestInfo(AccessLog accessLog, HttpServletRequest request) {
        accessLog.setRequestUrl(request.getRequestURI());
        accessLog.setRequestMethod(request.getMethod());
        accessLog.setClientIp(getClientIp(request));
        accessLog.setUserAgent(request.getHeader("User-Agent"));

        Map<String, String[]> parameterMap = request.getParameterMap();
        if (!parameterMap.isEmpty()) {
            try {
                accessLog.setRequestParams(objectMapper.writeValueAsString(parameterMap));
            } catch (Exception e) {
                accessLog.setRequestParams(Arrays.toString(parameterMap.entrySet().toArray()));
            }
        }
    }

    private void fillMethodInfo(AccessLog accessLog, ProceedingJoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        RequiresPermission permissionAnnotation = method.getAnnotation(RequiresPermission.class);
        if (permissionAnnotation != null && !permissionAnnotation.description().isEmpty()) {
            accessLog.setOperationDesc(permissionAnnotation.description());
        } else {
            accessLog.setOperationDesc(method.getName());
        }

        Object[] args = joinPoint.getArgs();
        if (args != null && args.length > 0) {
            try {
                StringBuilder sb = new StringBuilder();
                for (Object arg : args) {
                    if (arg != null && !isServletRequest(arg)) {
                        sb.append(objectMapper.writeValueAsString(arg)).append("; ");
                    }
                }
                if (sb.length() > 0) {
                    String body = sb.toString();
                    accessLog.setRequestBody(body.length() > 2000 ? body.substring(0, 2000) : body);
                }
            } catch (Exception e) {
                accessLog.setRequestBody("参数解析失败");
            }
        }
    }

    private void fillUserInfo(AccessLog accessLog) {
        UserContext.CurrentUser currentUser = UserContext.getCurrentUser();
        if (currentUser != null) {
            accessLog.setOperatorId(currentUser.getUserId());
            accessLog.setOperatorName(currentUser.getUsername());
        }
    }

    private void fillResponseInfo(AccessLog accessLog, Object result) {
        if (result instanceof Result) {
            Result<?> apiResult = (Result<?>) result;
            accessLog.setResponseStatus(apiResult.getCode());
            try {
                String responseJson = objectMapper.writeValueAsString(apiResult);
                accessLog.setResponseBody(responseJson.length() > 2000 ? responseJson.substring(0, 2000) : responseJson);
            } catch (Exception e) {
                accessLog.setResponseBody("响应解析失败");
            }
        } else {
            accessLog.setResponseStatus(200);
            if (result != null) {
                try {
                    String responseJson = objectMapper.writeValueAsString(result);
                    accessLog.setResponseBody(responseJson.length() > 2000 ? responseJson.substring(0, 2000) : responseJson);
                } catch (Exception e) {
                    accessLog.setResponseBody(result.toString());
                }
            }
        }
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

    private boolean isServletRequest(Object obj) {
        return obj instanceof HttpServletRequest ||
                obj instanceof javax.servlet.http.HttpServletResponse ||
                obj.getClass().getName().contains("Request") ||
                obj.getClass().getName().contains("Response");
    }
}