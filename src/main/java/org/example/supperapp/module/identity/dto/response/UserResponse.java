package org.example.supperapp.module.identity.dto.response;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.example.supperapp.module.identity.entity.OAuthAccount;
import org.example.supperapp.module.identity.entity.User2FA;
import org.example.supperapp.module.identity.entity.UserRole;
import org.example.supperapp.module.identity.enums.UserStatus;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class UserResponse {
    String email;
    String phone;
    String passwordHash;
    UserStatus status = UserStatus.ACTIVE;
    Boolean emailVerified = false;
    Boolean phoneVerified = false;
    Set<UserRole> userRoles = new HashSet<>();
    User2FA user2FA;
    Set<OAuthAccount> oauthAccounts = new HashSet<>();
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
    String createdBy;
    String updatedBy;
}
