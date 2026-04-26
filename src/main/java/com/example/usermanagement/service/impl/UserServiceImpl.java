package com.example.usermanagement.service.impl;

import com.example.usermanagement.context.DataScopeContext;
import com.example.usermanagement.context.UserContext;
import com.example.usermanagement.dao.UserRepository;
import com.example.usermanagement.dto.UserDTO;
import com.example.usermanagement.entity.User;
import com.example.usermanagement.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(rollbackFor = Exception.class)
public class UserServiceImpl implements UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);

    @Autowired
    private UserRepository userRepository;

    @Override
    public User createUser(UserDTO userDTO) {
        if (userRepository.existsByUsername(userDTO.getUsername())) {
            throw new IllegalArgumentException("用户名已存在");
        }
        if (userRepository.existsByEmail(userDTO.getEmail())) {
            throw new IllegalArgumentException("邮箱已存在");
        }

        User user = new User();
        BeanUtils.copyProperties(userDTO, user);

        UserContext.CurrentUser currentUser = UserContext.getCurrentUser();
        if (currentUser != null) {
            user.setCreateBy(currentUser.getUserId());
            user.setCreateByName(currentUser.getUsername());
            user.setDeptId(currentUser.getDeptId());
            user.setDeptName(currentUser.getDeptName());
            String requestId = UserContext.getRequestId();
            logger.info("【用户创建-{}】设置创建人信息 - createBy: {}, createByName: {}, deptId: {}",
                    requestId, currentUser.getUserId(), currentUser.getUsername(), currentUser.getDeptId());
        }

        return userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> getUserById(Long id) {
        Optional<User> userOpt = userRepository.findById(id);
        
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (!hasDataPermission(user)) {
                String requestId = UserContext.getRequestId();
                logger.warn("【数据权限-{}】用户无权限查看该数据，用户ID: {}", requestId, id);
                return Optional.empty();
            }
        }
        
        return userOpt;
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> getAllUsers() {
        String requestId = UserContext.getRequestId();
        DataScopeContext.DataScopeInfo scopeInfo = DataScopeContext.getDataScopeInfo();

        if (scopeInfo == null || !scopeInfo.isEnabled()) {
            logger.info("【数据权限-{}】数据权限未启用，查询所有用户", requestId);
            return userRepository.findAll();
        }

        Long deptId = scopeInfo.getDeptId();
        Long userId = scopeInfo.getUserId();
        String scopeType = scopeInfo.getScopeType();

        logger.info("【数据权限-{}】应用数据权限过滤 - type: {}, deptId: {}, userId: {}",
                requestId, scopeType, deptId, userId);

        switch (scopeType) {
            case "DEPT_ONLY":
                if (deptId != null) {
                    return userRepository.findByDeptId(deptId);
                }
                break;
            case "SELF_ONLY":
                if (userId != null) {
                    return userRepository.findByCreateBy(userId);
                }
                break;
            case "DEPT_AND_SELF":
                if (deptId != null && userId != null) {
                    return userRepository.findByDeptIdOrCreateBy(deptId, userId);
                } else if (deptId != null) {
                    return userRepository.findByDeptId(deptId);
                } else if (userId != null) {
                    return userRepository.findByCreateBy(userId);
                }
                break;
            default:
                break;
        }

        return userRepository.findAll();
    }

    @Override
    public User updateUser(Long id, UserDTO userDTO) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        if (!hasDataPermission(user)) {
            String requestId = UserContext.getRequestId();
            logger.warn("【数据权限-{}】用户无权限修改该数据，用户ID: {}", requestId, id);
            throw new IllegalArgumentException("没有权限修改该用户");
        }

        if (userRepository.existsByUsernameAndIdNot(userDTO.getUsername(), id)) {
            throw new IllegalArgumentException("用户名已存在");
        }
        if (userRepository.existsByEmailAndIdNot(userDTO.getEmail(), id)) {
            throw new IllegalArgumentException("邮箱已存在");
        }

        BeanUtils.copyProperties(userDTO, user);
        return userRepository.save(user);
    }

    @Override
    public void deleteUser(Long id) {
        Optional<User> userOpt = userRepository.findById(id);
        if (!userOpt.isPresent()) {
            throw new IllegalArgumentException("用户不存在");
        }

        User user = userOpt.get();
        if (!hasDataPermission(user)) {
            String requestId = UserContext.getRequestId();
            logger.warn("【数据权限-{}】用户无权限删除该数据，用户ID: {}", requestId, id);
            throw new IllegalArgumentException("没有权限删除该用户");
        }

        userRepository.deleteById(id);
    }

    private boolean hasDataPermission(User user) {
        DataScopeContext.DataScopeInfo scopeInfo = DataScopeContext.getDataScopeInfo();
        
        if (scopeInfo == null || !scopeInfo.isEnabled()) {
            return true;
        }

        UserContext.CurrentUser currentUser = UserContext.getCurrentUser();
        if (currentUser != null && currentUser.isAdmin()) {
            return true;
        }

        Long deptId = scopeInfo.getDeptId();
        Long userId = scopeInfo.getUserId();
        String scopeType = scopeInfo.getScopeType();

        switch (scopeType) {
            case "DEPT_ONLY":
                return deptId != null && deptId.equals(user.getDeptId());
            case "SELF_ONLY":
                return userId != null && userId.equals(user.getCreateBy());
            case "DEPT_AND_SELF":
                return (deptId != null && deptId.equals(user.getDeptId())) ||
                       (userId != null && userId.equals(user.getCreateBy()));
            default:
                return true;
        }
    }
}