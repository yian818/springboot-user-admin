package com.example.usermanagement.service;

import com.example.usermanagement.dto.UserDTO;
import com.example.usermanagement.entity.User;

import java.util.List;
import java.util.Optional;

public interface UserService {

    User createUser(UserDTO userDTO);

    Optional<User> getUserById(Long id);

    List<User> getAllUsers();

    User updateUser(Long id, UserDTO userDTO);

    void deleteUser(Long id);
}