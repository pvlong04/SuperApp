# 📚 Hướng Dẫn JWT & RBAC — Phần 2: Code Từng File

> Step-by-step implement, mỗi file đều giải thích TẠI SAO viết như vậy.

---

## Bước 1: Thêm Dependencies

Mở file `build.gradle`, thêm vào block `dependencies`:

```groovy
// --- Spring Security -----------------------------------------------
// Framework bảo mật — tự động chặn tất cả request nếu chưa config
implementation 'org.springframework.boot:spring-boot-starter-security'

// --- JWT Library (JJWT) -------------------------------------------
// Thư viện tạo + verify JWT tokens
// Chia 3 jar: api (interface), impl (code thực), jackson (parse JSON)
implementation 'io.jsonwebtoken:jjwt-api:0.12.6'
runtimeOnly   'io.jsonwebtoken:jjwt-impl:0.12.6'
runtimeOnly   'io.jsonwebtoken:jjwt-jackson:0.12.6'

// --- Security Test -------------------------------------------------
testImplementation 'org.springframework.boot:spring-boot-starter-security-test'
```

> ⚠️ Sau khi thêm, chạy `./gradlew build --refresh-dependencies` để download.

---

## Bước 2: JwtConfig.java

**Vị trí:** `common/config/JwtConfig.java`

```java
package org.example.supperapp.common.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Đọc cấu hình JWT từ application.yml:
 *   app:
 *     security:
 *       jwt:
 *         secret: "..."
 *         issuer: "superapp"
 *         access-token-ttl-minutes: 15
 *         refresh-token-ttl-days: 14
 *
 * Spring tự map kebab-case → camelCase:
 *   access-token-ttl-minutes → accessTokenTtlMinutes
 */
@Configuration                                    // Đánh dấu đây là config class
@ConfigurationProperties(prefix = "app.security.jwt") // Đọc từ prefix này trong YAML
@Getter
@Setter
public class JwtConfig {
    private String secret;                // JWT signing secret (>= 64 bytes)
    private String issuer;                // Tên app (ghi vào claim "iss")
    private int accessTokenTtlMinutes;    // Access token sống bao lâu (15 phút)
    private int refreshTokenTtlDays;      // Refresh token sống bao lâu (14 ngày)
}
```

**Giải thích:**
- `@ConfigurationProperties` = Spring đọc giá trị từ YAML rồi tự gán vào fields
- Bạn KHÔNG cần parse YAML thủ công, Spring lo hết
- Khi cần dùng, inject `JwtConfig` vào class khác qua constructor

---

## Bước 3: JwtTokenProvider.java

**Vị trí:** `common/security/JwtTokenProvider.java`

```java
package org.example.supperapp.common.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.supperapp.common.config.JwtConfig;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.*;

@Component       // Spring quản lý class này (tạo 1 instance duy nhất)
@Slf4j           // Tự tạo biến `log` để ghi log
@RequiredArgsConstructor  // Lombok tạo constructor inject JwtConfig
public class JwtTokenProvider {

    private final JwtConfig jwtConfig;
    private SecretKey secretKey;   // Key dùng để ký/verify JWT

    /**
     * @PostConstruct chạy SAU KHI Spring tạo xong object này.
     * Convert secret string → SecretKey object 1 lần duy nhất.
     */
    @PostConstruct
    public void init() {
        // Decode Base64 secret → byte[] → SecretKey
        byte[] keyBytes = Decoders.BASE64.decode(jwtConfig.getSecret());
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    // ===== TẠO ACCESS TOKEN (JWT) =====
    /**
     * @param userId   ID của user (UUID)
     * @param roles    Danh sách role: ["USER", "MERCHANT"]
     * @param sessionId ID session (để track device)
     * @return JWT token string: "eyJhbG..."
     */
    public String generateAccessToken(UUID userId, Set<String> roles, UUID sessionId) {
        Date now = new Date();
        // Tính thời gian hết hạn: now + 15 phút (đổi ra milliseconds)
        // Dùng 60000L để tránh tràn số (Integer Overflow) nếu TTL lớn
        Date expiry = new Date(now.getTime() + jwtConfig.getAccessTokenTtlMinutes() * 60000L);

        return Jwts.builder()
                .subject(String.valueOf(userId))                  // Claim "sub" = userId (an toàn với null)
                .claim("roles", roles)                            // Custom claim: danh sách role
                // Custom claim: session id (tránh NullPointerException nếu sessionId chưa có)
                .claim("sid", sessionId != null ? sessionId.toString() : null)
                .issuer(jwtConfig.getIssuer())                    // Claim "iss" = "superapp"
                .issuedAt(now)                                    // Claim "iat" = thời điểm tạo
                .expiration(expiry)                               // Claim "exp" = thời điểm hết hạn
                .signWith(secretKey)                              // Ký bằng secret key
                .compact();                                       // Build → chuỗi JWT
    }

    // ===== TẠO REFRESH TOKEN (random UUID, KHÔNG phải JWT) =====
    /**
     * Refresh token chỉ là random string, hash trước khi lưu DB.
     */
    public String generateRefreshToken() {
        return UUID.randomUUID().toString();
    }

    // ===== VERIFY + PARSE TOKEN =====
    /**
     * @param token  JWT string từ header Authorization
     * @return Claims (payload) nếu token hợp lệ
     * @throws JwtException nếu token sai/hết hạn
     *
     * Bên trong, JJWT tự động kiểm tra:
     *   1. Chữ ký có khớp không (dùng secretKey)
     *   2. Token hết hạn chưa (exp < now?)
     *   3. Format có đúng không (3 phần, base64)
     */
    public Claims validateAndParse(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)         // Dùng key để verify signature
                .build()
                .parseSignedClaims(token)      // Parse + verify
                .getPayload();                 // Lấy payload (claims)
    }

    // ===== HELPER: Lấy userId từ Claims =====
    public UUID getUserId(Claims claims) {
        return UUID.fromString(claims.getSubject());
    }

    // ===== HELPER: Lấy roles từ Claims =====
    @SuppressWarnings("unchecked")
    public Set<String> getRoles(Claims claims) {
        List<String> roles = claims.get("roles", List.class);
        return roles != null ? new HashSet<>(roles) : Set.of();
    }

    // ===== HELPER: Lấy sessionId từ Claims =====
    public UUID getSessionId(Claims claims) {
        String sid = claims.get("sid", String.class);
        return sid != null ? UUID.fromString(sid) : null;
    }
}
```

---

## Bước 4: CustomUserDetails.java

**Vị trí:** `common/security/CustomUserDetails.java`

```java
package org.example.supperapp.common.security;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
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
 */
@Getter
@Builder
@AllArgsConstructor
public class CustomUserDetails implements UserDetails {

    private UUID userId;          // ID user trong DB
    private String email;         // Email (dùng làm username)
    private String password;      // Password hash (dùng khi login verify)
    private UUID sessionId;       // Session ID (từ JWT claim "sid")
    private boolean enabled;      // Account có active không (false = bị ban)
    private Set<String> roles;    // Role names: ["USER", "MERCHANT"]

    // ===== Spring Security gọi method này để biết user có quyền gì =====
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // Spring Security yêu cầu role phải có prefix "ROLE_"
        // "USER" → "ROLE_USER" → để dùng được hasRole("USER")
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .collect(Collectors.toSet());
    }

    @Override
    public String getUsername() {
        return email;   // Spring Security dùng "username" = email của bạn
    }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return enabled; } // Ban = locked

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return enabled; }
}
```

---

## Bước 5: JwtAuthenticationFilter.java

**Vị trí:** `common/security/JwtAuthenticationFilter.java`

```java
package org.example.supperapp.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

/**
 * Filter này chạy MỖI REQUEST trước khi tới Controller.
 *
 * Nhiệm vụ:
 *   1. Đọc header "Authorization: Bearer eyJhbG..."
 *   2. Parse JWT token → lấy userId, roles
 *   3. Tạo CustomUserDetails → set vào SecurityContext
 *   4. Các filter sau (AuthorizationFilter) sẽ dựa vào SecurityContext
 *      để quyết định cho phép hay chặn request
 *
 * OncePerRequestFilter = Spring đảm bảo filter này chỉ chạy 1 lần/request
 * (tránh trường hợp forward/include chạy lại)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain    // Chuỗi filter tiếp theo
    ) throws ServletException, IOException {

        try {
            // --- Bước 1: Lấy token từ header ---
            String token = extractTokenFromHeader(request);

            // Không có token → bỏ qua, để SecurityConfig xử lý (permitAll/authenticated)
            if (token == null) {
                filterChain.doFilter(request, response);
                return;
            }

            // --- Bước 2: Verify + parse token ---
            Claims claims = jwtTokenProvider.validateAndParse(token);
            UUID userId = jwtTokenProvider.getUserId(claims);
            Set<String> roles = jwtTokenProvider.getRoles(claims);
            UUID sessionId = jwtTokenProvider.getSessionId(claims);

            // --- Bước 3: Tạo CustomUserDetails ---
            CustomUserDetails userDetails = CustomUserDetails.builder()
                    .userId(userId)
                    .roles(roles)
                    .sessionId(sessionId)
                    .enabled(true)
                    .build();

            // --- Bước 4: Set vào SecurityContext ---
            // UsernamePasswordAuthenticationToken = object Spring Security hiểu
            // Tham số: (principal, credentials, authorities)
            //   principal = userDetails (ai đang đăng nhập)
            //   credentials = null (không cần password nữa, đã verify JWT rồi)
            //   authorities = roles (quyền hạn)
            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );

            // Gắn thêm thông tin request (IP, session) vào auth token
            authToken.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(request)
            );

            // SET vào SecurityContext — từ đây Controller có thể lấy user
            SecurityContextHolder.getContext().setAuthentication(authToken);

        } catch (JwtException e) {
            // Token không hợp lệ (sai chữ ký, hết hạn...)
            // Không set SecurityContext → request sẽ bị chặn nếu cần auth
            log.debug("Invalid JWT token: {}", e.getMessage());
        }

        // Tiếp tục chuỗi filter (bất kể có token hay không)
        filterChain.doFilter(request, response);
    }

    /**
     * Lấy token từ header "Authorization: Bearer eyJhbG..."
     * @return token string hoặc null nếu không có
     */
    private String extractTokenFromHeader(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");

        // Kiểm tra: có header + bắt đầu bằng "Bearer "
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);  // Cắt bỏ "Bearer " → còn token
        }
        return null;
    }
}
```

---

## Bước 6: SecurityConfig.java

**Vị trí:** `common/config/SecurityConfig.java`

```java
package org.example.supperapp.common.config;

import lombok.RequiredArgsConstructor;
import org.example.supperapp.common.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * File CẤU HÌNH CHÍNH cho bảo mật — quyết định:
 *   - Endpoint nào PUBLIC (ai cũng vào được)
 *   - Endpoint nào cần ĐĂNG NHẬP
 *   - Endpoint nào cần ROLE cụ thể
 *   - Thứ tự chạy các filter
 *
 * ⚠️ Các path dưới đây khớp với api-catalog.md (docs/06-api-design/)
 */
@Configuration
@EnableWebSecurity        // Bật Spring Security
@EnableMethodSecurity     // Bật @PreAuthorize trên method level
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // --- Tắt CSRF ---
            // CSRF protection dành cho form-based login (browser)
            // API dùng JWT → stateless → không cần CSRF
            .csrf(AbstractHttpConfigurer::disable)

            // --- Stateless Session ---
            // Không tạo HttpSession trên server (JWT = stateless)
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            // --- Phân quyền theo URL ---
            .authorizeHttpRequests(auth -> auth
                // ======= PUBLIC endpoints (không cần token) =======

                // Auth endpoints (§2.1 api-catalog)
                // Đăng ký, đăng nhập, OTP, OAuth, refresh token
                .requestMatchers(
                    "/v1/auth/register",
                    "/v1/auth/login",
                    "/v1/auth/otp/request",
                    "/v1/auth/otp/verify",
                    "/v1/auth/oauth/**",
                    "/v1/auth/refresh"
                ).permitAll()

                // Catalog browsing — chỉ GET (§4.1 api-catalog)
                // Khách vãng lai xem sản phẩm, danh mục, brand
                .requestMatchers(HttpMethod.GET,
                    "/v1/catalog/categories/**",
                    "/v1/catalog/products/**",
                    "/v1/catalog/brands/**"
                ).permitAll()

                // Search — chỉ GET (§4.2 api-catalog)
                .requestMatchers(HttpMethod.GET,
                    "/v1/search/products",
                    "/v1/search/suggest",
                    "/v1/search/trending"
                ).permitAll()

                // Food restaurant browsing — chỉ GET (§5.1 api-catalog)
                .requestMatchers(HttpMethod.GET,
                    "/v1/delivery/food/restaurants/**"
                ).permitAll()

                // Bank supported list — public (§3.7 api-catalog)
                .requestMatchers(HttpMethod.GET,
                    "/v1/bank-accounts/supported-banks"
                ).permitAll()

                // Actuator health & info
                .requestMatchers(
                    "/actuator/health",
                    "/actuator/info"
                ).permitAll()

                // ======= ROLE-based endpoints =======
                // ⚠️ ADMIN có quyền truy cập TẤT CẢ API trong hệ thống

                // ADMIN-only endpoints
                .requestMatchers("/v1/admin/**").hasRole("ADMIN")
                .requestMatchers("/actuator/prometheus").hasRole("ADMIN")

                // MERCHANT endpoints — ADMIN cũng vào được
                // RoleName.java chỉ có: USER, MERCHANT, DRIVER, ADMIN
                // Seller (bán hàng) và Restaurant (nhà hàng) đều dùng role MERCHANT
                .requestMatchers("/v1/seller/**").hasAnyRole("MERCHANT", "ADMIN")
                .requestMatchers("/v1/restaurant/**").hasAnyRole("MERCHANT", "ADMIN")

                // DRIVER endpoints — ADMIN cũng vào được
                .requestMatchers("/v1/driver/**").hasAnyRole("DRIVER", "ADMIN")

                // ======= Tất cả còn lại → phải đăng nhập (bất kỳ role nào) =======
                // Ví dụ: /v1/wallet/**, /v1/orders/**, /v1/carts/**,
                //         /v1/users/me, /v1/notifications/**, ...
                .anyRequest().authenticated()
            )

            // --- Thêm JwtFilter VÀO TRƯỚC UsernamePasswordFilter ---
            // Spring Security có filter mặc định xử lý form login
            // Ta thêm JwtFilter chạy TRƯỚC nó → JWT được xử lý trước
            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }

    /**
     * Bean mã hóa password — dùng BCrypt.
     * Inject bean này ở bất kỳ Service nào cần hash/verify password.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

---

## Bước 7: SecurityUtils.java (Helper)

**Vị trí:** `common/security/SecurityUtils.java`  *(file mới)*

```java
package org.example.supperapp.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

/**
 * Helper class — dùng trong Controller/Service để lấy thông tin user hiện tại.
 *
 * Ví dụ sử dụng:
 *   UUID userId = SecurityUtils.getCurrentUserId();
 *   // → dùng userId để query DB: userRepository.findById(userId)
 */
public final class SecurityUtils {

    private SecurityUtils() {} // Không cho tạo instance (utility class)

    /**
     * Lấy CustomUserDetails của user đang đăng nhập.
     * @return CustomUserDetails hoặc null nếu chưa đăng nhập
     */
    public static CustomUserDetails getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails) {
            return (CustomUserDetails) auth.getPrincipal();
        }
        return null;
    }

    /**
     * Lấy userId (UUID) của user đang đăng nhập.
     * @throws IllegalStateException nếu chưa đăng nhập
     */
    public static UUID getCurrentUserId() {
        CustomUserDetails user = getCurrentUser();
        if (user == null) {
            throw new IllegalStateException("No authenticated user found");
        }
        return user.getUserId();
    }

    /**
     * Lấy sessionId từ JWT token.
     */
    public static UUID getCurrentSessionId() {
        CustomUserDetails user = getCurrentUser();
        return user != null ? user.getSessionId() : null;
    }
}
```

---

## Bước 8: Repositories bổ sung

### RoleRepository.java *(file mới)*

**Vị trí:** `module/identity/repository/RoleRepository.java`

```java
package org.example.supperapp.module.identity.repository;

import org.example.supperapp.module.identity.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface RoleRepository extends JpaRepository<Role, UUID> {
    /**
     * Tìm role theo tên. Ví dụ: findByName("USER")
     * Spring Data JPA tự tạo query:
     *   SELECT * FROM roles WHERE name = ?
     */
    Optional<Role> findByName(String name);
}
```

### UserRepository.java *(sửa thêm methods)*

```java
@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);
    Optional<User> findByPhone(String phone);
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);
}
```

### RefreshTokenRepository.java *(file mới)*

**Vị trí:** `module/session/repository/RefreshTokenRepository.java`

```java
package org.example.supperapp.module.session.repository;

import org.example.supperapp.module.session.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /** Revoke tất cả refresh tokens của 1 user (logout all devices) */
    @Modifying  // Cần annotation này cho UPDATE/DELETE queries
    @Query("UPDATE RefreshToken rt SET rt.revoked = true WHERE rt.userId = :userId")
    void revokeAllByUserId(UUID userId);
}
```

### UserSessionRepository.java *(file mới)*

**Vị trí:** `module/session/repository/UserSessionRepository.java`

```java
package org.example.supperapp.module.session.repository;

import org.example.supperapp.module.session.entity.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {
    List<UserSession> findAllByUserId(UUID userId);
    void deleteAllByUserId(UUID userId);
}
```

---

> **Tiếp theo:** Xem [Phần 3 — Permission Evaluator, Error Handling & Testing](jwt-rbac-guide-part3.md)
