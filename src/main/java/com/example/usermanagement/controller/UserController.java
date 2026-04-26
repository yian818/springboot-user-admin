package com.example.usermanagement.controller;

import com.example.usermanagement.annotation.DataScope;
import com.example.usermanagement.annotation.RateLimit;
import com.example.usermanagement.annotation.RequiresPermission;
import com.example.usermanagement.common.Result;
import com.example.usermanagement.dto.UserDTO;
import com.example.usermanagement.entity.User;
import com.example.usermanagement.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping
    @RequiresPermission(value = "user:create", description = "创建用户")
    @RateLimit(value = 10, timeWindow = 60, type = RateLimit.LimitType.IP, message = "创建用户操作过于频繁，请稍后再试")
    public Result<User> createUser(@Valid @RequestBody UserDTO userDTO) {
        User user = userService.createUser(userDTO);
        return Result.success("创建成功", user);
    }

    @GetMapping("/{id}")
    @RequiresPermission(value = "user:view", description = "查看用户详情")
    @RateLimit(value = 30, timeWindow = 60, type = RateLimit.LimitType.IP, message = "查询操作过于频繁，请稍后再试")
    @DataScope(type = DataScope.DataScopeType.DEPT_AND_SELF)
    public Result<User> getUserById(@PathVariable Long id) {
        Optional<User> userOpt = userService.getUserById(id);
        return userOpt.map(Result::success)
                .orElse(Result.error(404, "用户不存在"));
    }

    @GetMapping
    @RequiresPermission(value = "user:list", description = "查看用户列表")
    @RateLimit(value = 30, timeWindow = 60, type = RateLimit.LimitType.IP, message = "查询操作过于频繁，请稍后再试")
    @DataScope(type = DataScope.DataScopeType.DEPT_AND_SELF)
    public Result<List<User>> getAllUsers() {
        List<User> users = userService.getAllUsers();
        return Result.success(users);
    }

    @PutMapping("/{id}")
    @RequiresPermission(value = "user:update", description = "更新用户")
    @RateLimit(value = 10, timeWindow = 60, type = RateLimit.LimitType.IP, message = "更新操作过于频繁，请稍后再试")
    @DataScope(type = DataScope.DataScopeType.DEPT_AND_SELF)
    public Result<User> updateUser(@PathVariable Long id, @Valid @RequestBody UserDTO userDTO) {
        User user = userService.updateUser(id, userDTO);
        return Result.success("更新成功", user);
    }

    @DeleteMapping("/{id}")
    @RequiresPermission(value = "user:delete", description = "删除用户")
    @RateLimit(value = 5, timeWindow = 60, type = RateLimit.LimitType.IP, message = "删除操作过于频繁，请稍后再试")
    @DataScope(type = DataScope.DataScopeType.DEPT_AND_SELF)
    public Result<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return Result.success("删除成功", null);
    }
}