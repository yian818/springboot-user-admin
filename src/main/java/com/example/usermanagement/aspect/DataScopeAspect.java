package com.example.usermanagement.aspect;

import com.example.usermanagement.annotation.DataScope;
import com.example.usermanagement.context.DataScopeContext;
import com.example.usermanagement.context.UserContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

@Aspect
@Component
public class DataScopeAspect {

    private static final Logger logger = LoggerFactory.getLogger(DataScopeAspect.class);

    @Around("@annotation(com.example.usermanagement.annotation.DataScope) || @within(com.example.usermanagement.annotation.DataScope)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        String requestId = UserContext.getRequestId();
        
        try {
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            Method method = signature.getMethod();
            Class<?> clazz = method.getDeclaringClass();

            DataScope dataScope = getDataScopeAnnotation(method, clazz);
            if (dataScope == null) {
                return joinPoint.proceed();
            }

            UserContext.CurrentUser currentUser = UserContext.getCurrentUser();
            
            if (currentUser != null && currentUser.isAdmin()) {
                logger.info("【数据权限-{}】管理员用户，跳过数据权限过滤", requestId);
                DataScopeContext.setDataScopeInfo(new DataScopeContext.DataScopeInfo());
                return joinPoint.proceed();
            }

            DataScopeContext.DataScopeInfo scopeInfo = buildDataScopeInfo(dataScope, currentUser, requestId);
            DataScopeContext.setDataScopeInfo(scopeInfo);

            logger.info("【数据权限-{}】数据权限过滤已启用 - 类型: {}, 部门ID: {}, 用户ID: {}",
                    requestId, scopeInfo.getScopeType(), scopeInfo.getDeptId(), scopeInfo.getUserId());

            return joinPoint.proceed();

        } finally {
            DataScopeContext.clear();
            logger.debug("【数据权限-{}】数据权限上下文已清理", requestId);
        }
    }

    private DataScope getDataScopeAnnotation(Method method, Class<?> clazz) {
        if (method.isAnnotationPresent(DataScope.class)) {
            return method.getAnnotation(DataScope.class);
        }
        if (clazz.isAnnotationPresent(DataScope.class)) {
            return clazz.getAnnotation(DataScope.class);
        }
        return null;
    }

    private DataScopeContext.DataScopeInfo buildDataScopeInfo(
            DataScope dataScope, 
            UserContext.CurrentUser currentUser,
            String requestId) {
        
        DataScopeContext.DataScopeInfo scopeInfo = new DataScopeContext.DataScopeInfo();
        
        if (currentUser == null) {
            logger.warn("【数据权限-{}】当前用户为空，数据权限可能无法正常过滤", requestId);
            scopeInfo.setEnabled(false);
            return scopeInfo;
        }

        scopeInfo.setDeptId(currentUser.getDeptId());
        scopeInfo.setUserId(currentUser.getUserId());
        scopeInfo.setScopeType(dataScope.type().name());
        scopeInfo.setEnabled(true);

        return scopeInfo;
    }
}