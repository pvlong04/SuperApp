package org.example.supperapp.module.identity.service.Imp;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.example.supperapp.module.identity.dto.request.UserRequest;
import org.example.supperapp.module.identity.dto.response.UserResponse;
import org.example.supperapp.module.identity.mapper.UserMapper;
import org.example.supperapp.module.identity.repository.UserRepository;
import org.example.supperapp.module.identity.service.UserService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class UserServiceImp implements UserService {
    UserRepository repo;
    UserMapper mapper;


    public UserResponse register(UserRequest request) {
        return mapper.toUserResponse(repo.save(mapper.toUser(request)));
    }

    public List<UserResponse> getAllUsers() {
        return repo.findAll().stream()
                .map(mapper::toUserResponse)
                .toList();
    }

    public UserResponse getUserById(UUID userId) {
        return mapper.toUserResponse(repo.findById(userId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy người dùng")));
    }
}
