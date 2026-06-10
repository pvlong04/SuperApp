package org.example.supperapp.module.identity.service;

import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.example.supperapp.module.identity.dto.request.UserRequest;
import org.example.supperapp.module.identity.dto.response.UserResponse;

import java.util.List;
import java.util.UUID;

public interface UserService {

    UserResponse register(UserRequest request);

    List<UserResponse> getAllUsers();

    UserResponse getUserById(UUID userId);
}
