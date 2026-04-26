package com.example.usermanagement.interceptor;

import com.example.usermanagement.annotation.RequiresPermission;
import com.example.usermanagement.context.UserContext;
import com.example.usermanagement.exception.PermissionException;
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

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        HandlerMethod handlerMethod = (HandlerMethod) handler;
        Method method = handlerMethod.getMethod();
        Class<?> clazz = method.getDeclaringClass();

        String userIdHeader = request.getHeader("X-User-Id");
        String usernameHeader = request.getHeader("X-Username");
        String permissionsHeader = request.getHeader("X-Permissions");

        if (userIdHeader != null && !userIdHeader.isEmpty()) {
            UserContext.CurrentUser currentUser = new UserContext.CurrentUser();
            try {
                currentUser.setUserId(Long.parseLong(userIdHeader));
            } catch (NumberFormatException e) {
                currentUser.setUserId(null);
            }
            currentUser.setUsername(usernameHeader);
            currentUser.setPermissions(permissionsHeader);
            UserContext.setCurrentUser(currentUser);
        }

        RequiresPermission permissionAnnotation = getPermissionAnnotation(method, clazz);
        if (permissionAnnotation != null) {
            checkPermission(permissionAnnotation);
        }

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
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

    private void checkPermission(RequiresPermission permissionAnnotation) {
        String requiredPermission = permissionAnnotation.value();
        if (requiredPermission == null || requiredPermission.isEmpty()) {
            return;
        }

        UserContext.CurrentUser currentUser = UserContext.getCurrentUser();
        if (currentUser == null) {
            throw new PermissionException(401, "未登录，请先登录");
        }

        String userPermissions = currentUser.getPermissions();
        if (userPermissions == null || userPermissions.isEmpty()) {
            throw new PermissionException("没有权限执行此操作");
        }

        List<String> permissionList = Arrays.asList(userPermissions.split(","));
        if (!permissionList.contains(requiredPermission)) {
            throw new PermissionException("没有权限执行此操作，需要权限：" + requiredPermission);
        }
    }
}