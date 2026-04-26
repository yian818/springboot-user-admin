package com.example.usermanagement.interceptor;

import com.example.usermanagement.annotation.RequiresPermission;
import com.example.usermanagement.context.UserContext;
import com.example.usermanagement.exception.PermissionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

@Component
public class PermissionInterceptor implements HandlerInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(PermissionInterceptor.class);

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String requestUri = request.getRequestURI();
        String requestMethod = request.getMethod();

        String requestIdFromHeader = request.getHeader("X-Request-Id");
        if (requestIdFromHeader != null && !requestIdFromHeader.trim().isEmpty()) {
            UserContext.setRequestId(requestIdFromHeader.trim());
        }
        String requestId = UserContext.getRequestId();

        logger.info("【请求开始-{}】{} {}", requestId, requestMethod, requestUri);

        if (!(handler instanceof HandlerMethod)) {
            logger.debug("【权限校验-{}】非控制器方法，跳过权限校验", requestId);
            return true;
        }

        HandlerMethod handlerMethod = (HandlerMethod) handler;
        Method method = handlerMethod.getMethod();
        Class<?> clazz = method.getDeclaringClass();

        logger.debug("【权限校验-{}】目标方法: {}.{}", requestId, clazz.getSimpleName(), method.getName());

        String userIdHeader = request.getHeader("X-User-Id");
        String usernameHeader = request.getHeader("X-Username");
        String permissionsHeader = request.getHeader("X-Permissions");
        String deptIdHeader = request.getHeader("X-Dept-Id");
        String deptNameHeader = request.getHeader("X-Dept-Name");
        String roleCodeHeader = request.getHeader("X-Role-Code");
        String isAdminHeader = request.getHeader("X-Is-Admin");

        logger.info("【权限校验-{}】请求头用户信息 - UserId: {}, Username: {}, Permissions: {}, DeptId: {}, RoleCode: {}, IsAdmin: {}",
                requestId, userIdHeader, usernameHeader, permissionsHeader, deptIdHeader, roleCodeHeader, isAdminHeader);

        if (userIdHeader != null && !userIdHeader.trim().isEmpty()) {
            UserContext.CurrentUser currentUser = new UserContext.CurrentUser();
            try {
                currentUser.setUserId(Long.parseLong(userIdHeader.trim()));
            } catch (NumberFormatException e) {
                logger.warn("【权限校验-{}】用户ID格式错误: {}", requestId, userIdHeader);
                currentUser.setUserId(null);
            }
            currentUser.setUsername(usernameHeader != null ? usernameHeader.trim() : null);
            currentUser.setPermissions(permissionsHeader != null ? permissionsHeader.trim() : null);
            
            if (deptIdHeader != null && !deptIdHeader.trim().isEmpty()) {
                try {
                    currentUser.setDeptId(Long.parseLong(deptIdHeader.trim()));
                } catch (NumberFormatException e) {
                    logger.warn("【权限校验-{}】部门ID格式错误: {}", requestId, deptIdHeader);
                }
            }
            currentUser.setDeptName(deptNameHeader != null ? deptNameHeader.trim() : null);
            currentUser.setRoleCode(roleCodeHeader != null ? roleCodeHeader.trim() : null);
            currentUser.setAdmin("true".equalsIgnoreCase(isAdminHeader) || "1".equals(isAdminHeader));

            UserContext.setCurrentUser(currentUser);
            logger.info("【权限校验-{}】用户上下文已设置: userId={}, username={}, deptId={}, isAdmin={}",
                    requestId, currentUser.getUserId(), currentUser.getUsername(), 
                    currentUser.getDeptId(), currentUser.isAdmin());
        } else {
            logger.warn("【权限校验-{}】请求头未包含用户信息（X-User-Id为空）", requestId);
        }

        RequiresPermission permissionAnnotation = getPermissionAnnotation(method, clazz);
        if (permissionAnnotation != null) {
            String requiredPermission = permissionAnnotation.value();
            logger.info("【权限校验-{}】检测到权限注解，需要权限: {}, 描述: {}",
                    requestId, requiredPermission, permissionAnnotation.description());
            checkPermission(permissionAnnotation, requestId);
            logger.info("【权限校验-{}】权限校验通过", requestId);
        } else {
            logger.debug("【权限校验-{}】方法无权限注解，跳过权限校验", requestId);
        }

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        String requestId = UserContext.getRequestId();
        logger.debug("【权限校验-{}】请求完成，清理用户上下文", requestId);
        UserContext.clear();
    }

    private RequiresPermission getPermissionAnnotation(Method method, Class<?> clazz) {
        if (method.isAnnotationPresent(RequiresPermission.class)) {
            return method.getAnnotation(RequiresPermission.class);
        }
        if (clazz.isAnnotationPresent(RequiresPermission.class)) {
            return clazz.getAnnotation(RequiresPermission.class);
        }
        return null;
    }

    private void checkPermission(RequiresPermission permissionAnnotation, String requestId) {
        String requiredPermission = permissionAnnotation.value();
        
        if (requiredPermission == null || requiredPermission.trim().isEmpty()) {
            logger.debug("【权限校验-{}】权限值为空，跳过校验", requestId);
            return;
        }

        UserContext.CurrentUser currentUser = UserContext.getCurrentUser();
        if (currentUser == null) {
            logger.error("【权限校验失败-{}】用户上下文为空，未登录", requestId);
            throw new PermissionException(401, "未登录，请先登录");
        }

        if (currentUser.getUserId() == null) {
            logger.error("【权限校验失败-{}】用户ID为空", requestId);
            throw new PermissionException(401, "未登录，请先登录");
        }

        String userPermissions = currentUser.getPermissions();
        if (userPermissions == null || userPermissions.trim().isEmpty()) {
            logger.error("【权限校验失败-{}】用户权限为空，用户: {}", requestId, currentUser.getUsername());
            throw new PermissionException(403, "没有权限执行此操作");
        }

        List<String> permissionList = Arrays.asList(userPermissions.split(","));
        logger.debug("【权限校验-{}】用户权限列表: {}", requestId, permissionList);

        boolean hasPermission = false;
        for (String perm : permissionList) {
            if (perm != null && perm.trim().equals(requiredPermission.trim())) {
                hasPermission = true;
                break;
            }
        }

        if (!hasPermission) {
            logger.error("【权限校验失败-{}】用户 {} 缺少权限: {}", 
                    requestId, currentUser.getUsername(), requiredPermission);
            throw new PermissionException(403, "没有权限执行此操作，需要权限：" + requiredPermission);
        }
    }
}