package org.example.supperapp.module.identity.mapper;

import org.example.supperapp.module.identity.dto.request.UserRequest;
import org.example.supperapp.module.identity.dto.response.UserResponse;
import org.example.supperapp.module.identity.entity.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {
    User toUser(UserRequest request);

    UserResponse toUserResponse(User user);
}
