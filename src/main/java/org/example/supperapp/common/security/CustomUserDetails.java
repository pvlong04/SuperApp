package org.example.supperapp.common.security;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Cầu nối giữa User entity của bạn ↔ Spring Security.
 *
 * Spring Security KHÔNG biết User entity của bạn trông như thế nào.
 * Nó chỉ biết nói chuyện qua interface UserDetails.
 * Class này "dịch" User entity sang ngôn ngữ Spring Security hiểu.
 *
 * ╔═══════════════════════════════════════════════════════════════╗
 * ║  Dữ liệu đến từ đâu?                                       ║
 * ║                                                               ║
 * ║  Khi LOGIN:                                                   ║
 * ║    User entity (DB) → CustomUserDetails                       ║
 * ║    userId    ← User.id                                        ║
 * ║    email     ← User.email         (dùng làm username)         ║
 * ║    password  ← User.passwordHash  (verify khi login)          ║
 * ║    enabled   ← User.status == ACTIVE                          ║
 * ║    roles     ← User.userRoles → Role.name  ["USER","MERCHANT"]║
 * ║    sessionId ← UserSession.id     (tạo mới khi login)        ║
 * ║                                                               ║
 * ║  Khi REQUEST đã có JWT (qua JwtAuthenticationFilter):         ║
 * ║    JWT claims → CustomUserDetails                              ║
 * ║    userId    ← claims.subject                                  ║
 * ║    roles     ← claims.get("roles")                             ║
 * ║    sessionId ← claims.get("sessionId")                         ║
 * ║    (email, password, enabled KHÔNG cần vì đã verify rồi)     ║
 * ╚═══════════════════════════════════════════════════════════════╝
 */
@Getter
@Builder
@AllArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class CustomUserDetails implements UserDetails {

    // ==================== FIELDS ====================

    /**
     * ID user trong DB (users.id)
     * → Từ User.id khi login
     * → Từ JWT subject (claims.getSubject()) khi filter
     */
    UUID userId;

    /**
     * Email (dùng làm username cho Spring Security)
     * → Từ User.email
     * → Chỉ có khi login, khi từ JWT filter thì có thể null
     */
//    String email;
//    String username;
    String usernameOrEmail;
    /**
     * Password hash (dùng khi Spring Security verify password lúc login)
     * → Từ User.passwordHash
     * → Chỉ cần khi login flow, khi từ JWT filter thì null
     */
    String password;

    /**
     * Session ID (để track thiết bị đang đăng nhập)
     * → Từ UserSession.id (tạo mới mỗi lần login)
     * → Từ JWT claim "sessionId" khi filter
     */
    UUID sessionId;

    /**
     * Account có active không (false = bị ban/suspended)
     * → Từ User.status == UserStatus.ACTIVE
     * → Khi từ JWT filter, default = true (vì đã qua verify)
     */
    boolean enabled;

    /**
     * Tên các role: ["USER", "MERCHANT", "ADMIN", "DRIVER"]
     * → Từ User.userRoles → Role.name khi login
     * → Từ JWT claim "roles" khi filter
     */
    Set<String> roles;

    // ==================== SPRING SECURITY METHODS ====================

    /**
     * Spring Security gọi method này để biết user có quyền gì.
     *
     * Ví dụ: roles = ["USER", "MERCHANT"]
     * → return [ROLE_USER, ROLE_MERCHANT]
     *
     * Spring Security yêu cầu prefix "ROLE_" để dùng:
     *   @PreAuthorize("hasRole('USER')")     ← tự thêm ROLE_
     *   @PreAuthorize("hasAuthority('ROLE_USER')")  ← dùng trực tiếp
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (roles == null || roles.isEmpty()) {
            return Collections.emptySet();
        }
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .collect(Collectors.toSet());
    }

    /**
     * Spring Security dùng "username" để identify user.
     * Trong app của mình, username = email.
     */
    @Override
    public String getUsername() {
        return usernameOrEmail;
    }
    /**
     * Account chưa hết hạn? (luôn true vì mình không dùng tính năng này)
     */
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    /**
     * Account chưa bị khóa?
     * → false khi User.status = BANNED hoặc SUSPENDED (enabled = false)
     * → Spring Security sẽ từ chối login nếu return false
     */
    @Override
    public boolean isAccountNonLocked() {
        return enabled;
    }

    /**
     * Credentials (password) chưa hết hạn? (luôn true vì mình không dùng)
     */
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /**
     * Account có đang enabled không?
     * → Map trực tiếp với User.status == ACTIVE
     */
    @Override
    public boolean isEnabled() {
        return enabled;
    }
}