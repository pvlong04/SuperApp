# 📚 Hướng Dẫn JWT & RBAC — Phần 3: Permission, Error Handling & DTOs

---

## Bước 9: CustomPermissionEvaluator.java

**Vị trí:** `common/security/CustomPermissionEvaluator.java`

**Mục đích:** Kiểm tra ownership — user A không được sửa address của user B.

```java
package org.example.supperapp.common.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.PermissionEvaluator;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.io.Serializable;
import java.util.UUID;

/**
 * Kiểm tra ownership khi dùng @PreAuthorize("hasPermission(...)").
 *
 * Ví dụ trong Controller:
 *   @PreAuthorize("hasPermission(#id, 'Address', 'UPDATE')")
 *   @PutMapping("/users/me/addresses/{id}")
 *   public void update(@PathVariable UUID id) { ... }
 *
 * Spring sẽ gọi hasPermission(authentication, id, "Address", "UPDATE")
 * → method này return true/false → cho phép hoặc 403.
 *
 * Hiện tại ta implement cơ bản — sau này mở rộng thêm resource types.
 */
@Component
@Slf4j
public class CustomPermissionEvaluator implements PermissionEvaluator {

    /**
     * @param authentication  User hiện tại (từ SecurityContext)
     * @param targetId        ID của resource (ví dụ: address id)
     * @param targetType      Loại resource: "Address", "Order", "Review"...
     * @param permission      Hành động: "UPDATE", "DELETE", "READ"
     */
    @Override
    public boolean hasPermission(
            Authentication authentication,
            Object targetId,
            Object permission
    ) {
        // Method này dùng khi gọi hasPermission(object, 'permission')
        // Chưa cần implement phức tạp, return false = chặn mặc định
        log.warn("hasPermission(2-arg) called — not implemented");
        return false;
    }

    @Override
    public boolean hasPermission(
            Authentication authentication,
            Serializable targetId,
            String targetType,
            Object permission
    ) {
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails)) {
            return false;
        }

        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
        UUID currentUserId = user.getUserId();

        log.debug("Checking permission: user={}, targetType={}, targetId={}, action={}",
                currentUserId, targetType, targetId, permission);

        // TODO: Mở rộng theo từng resource type
        // Mỗi resource type sẽ inject repository tương ứng để check ownership
        // Ví dụ:
        //   case "Address" → addressRepository.findById(id) → check address.userId == currentUserId
        //   case "Order"   → orderRepository.findById(id)   → check order.userId == currentUserId

        return false; // Mặc định chặn — implement dần theo từng module
    }
}
```

**Đăng ký PermissionEvaluator vào Spring Security:**

Thêm vào `SecurityConfig.java`:

```java
@Bean
public MethodSecurityExpressionHandler methodSecurityExpressionHandler(
        CustomPermissionEvaluator permissionEvaluator) {
    DefaultMethodSecurityExpressionHandler handler = new DefaultMethodSecurityExpressionHandler();
    handler.setPermissionEvaluator(permissionEvaluator);
    return handler;
}
```

---

## Bước 10: Error Handling cho Auth

### ErrorCode.java — Thêm auth error codes

```java
// Thêm vào enum ErrorCode:

// 409 Conflict
DUPLICATE_EMAIL("E004", "Email already registered"),
DUPLICATE_PHONE("E005", "Phone number already registered"),

// 401 Unauthorized (thêm)
INVALID_CREDENTIALS("E104", "Invalid email/phone or password"),
ACCOUNT_BANNED("E105", "Account is banned"),
ACCOUNT_DELETED("E106", "Account has been deleted"),
REFRESH_TOKEN_INVALID("E107", "Refresh token is invalid or revoked"),
REFRESH_TOKEN_EXPIRED("E108", "Refresh token has expired"),
```

### BusinessException.java — Thêm getter và HTTP status

```java
package org.example.supperapp.common.exception;

import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter    // QUAN TRỌNG: phải có @Getter để handler lấy được errorCode
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
public class BusinessException extends RuntimeException {
    ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());  // Set message cho Exception
        this.errorCode = errorCode;
    }

    // Constructor với custom message (giữ errorCode gốc + thêm chi tiết)
    public BusinessException(ErrorCode errorCode, String detail) {
        super(errorCode.getMessage() + ": " + detail);
        this.errorCode = errorCode;
    }
}
```

### GlobalExceptionHandler.java — Xử lý auth exceptions

```java
package org.example.supperapp.common.exception;

import lombok.extern.slf4j.Slf4j;
import org.example.supperapp.common.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/**
 * Xử lý TẤT CẢ exceptions ở 1 nơi duy nhất.
 * Khi Controller throw exception → Spring tìm handler phù hợp ở đây.
 */
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // --- Business exceptions (do code mình throw) ---
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException e) {
        ErrorCode code = e.getErrorCode();
        HttpStatus status = mapToHttpStatus(code);
        return ResponseEntity.status(status)
                .body(ApiResponse.error(code.getCode(), e.getMessage()));
    }

    // --- Spring Security: chưa đăng nhập (401) ---
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuth(AuthenticationException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error("E101", "Authentication required"));
    }

    // --- Spring Security: không đủ quyền (403) ---
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error("E201", "Access denied"));
    }

    // --- Validation errors (400) ---
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("Validation failed");
        return ResponseEntity.badRequest()
                .body(ApiResponse.error("E001", message));
    }

    // --- Catch-all (500) ---
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneral(Exception e) {
        log.error("Unexpected error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("E501", "Internal server error"));
    }

    // Helper: map ErrorCode → HTTP status
    private HttpStatus mapToHttpStatus(ErrorCode code) {
        return switch (code) {
            case INVALID_INPUT, MISSING_PARAMETER, INVALID_PARAMETER -> HttpStatus.BAD_REQUEST;
            case UNAUTHORIZED, INVALID_TOKEN, EXPIRED_TOKEN,
                 INVALID_CREDENTIALS, ACCOUNT_BANNED, ACCOUNT_DELETED,
                 REFRESH_TOKEN_INVALID, REFRESH_TOKEN_EXPIRED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN, INSUFFICIENT_PERMISSIONS -> HttpStatus.FORBIDDEN;
            case RESOURCE_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case DUPLICATE_EMAIL, DUPLICATE_PHONE -> HttpStatus.CONFLICT;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
```

### ApiResponse.java — Thêm factory methods

```java
package org.example.supperapp.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

@Getter
@Builder
@AllArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
@JsonInclude(JsonInclude.Include.NON_NULL) // Không trả field null trong JSON
public class ApiResponse<T> {
    boolean success;
    String code;       // Error code (null khi success)
    String message;
    T data;            // Response data (null khi error)
    Instant timestamp;

    // Factory method cho response thành công CÓ data
    public static <T> ApiResponse<T> ok(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    // Factory method cho response thành công CÓ message
    public static <T> ApiResponse<T> ok(T data, String message) {
        return ApiResponse.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    // Factory method cho response lỗi
    public static <T> ApiResponse<T> error(String code, String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .code(code)
                .message(message)
                .timestamp(Instant.now())
                .build();
    }
}
```

---

## Bước 11: Auth DTOs (Request/Response)

### RegisterRequest.java *(file mới)*

**Vị trí:** `module/identity/dto/request/RegisterRequest.java`

```java
package org.example.supperapp.module.identity.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter @Setter @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RegisterRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    String email;

    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "^\\+?[0-9]{9,15}$", message = "Invalid phone format")
    String phone;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 100, message = "Password must be 8-100 characters")
    String password;
}
```

### LoginRequest.java *(file mới)*

```java
package org.example.supperapp.module.identity.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter @Setter @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LoginRequest {

    @NotBlank(message = "Email or phone is required")
    String identifier;    // Email hoặc phone — server tự phân biệt

    @NotBlank(message = "Password is required")
    String password;
}
```

### AuthResponse.java *(file mới)*

```java
package org.example.supperapp.module.identity.dto.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter @Setter @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AuthResponse {
    String accessToken;        // JWT access token
    String refreshToken;       // Random UUID refresh token
    long expiresIn;            // Seconds until access token expires (900 = 15 min)
    String tokenType;          // Luôn là "Bearer"
}
```

---

## Bước 12: application.yml — Tạo Base64 Secret

Mở terminal, chạy lệnh tạo secret:

```bash
# Linux/Mac:
openssl rand -base64 64

# Windows PowerShell:
[Convert]::ToBase64String((1..64 | ForEach-Object { Get-Random -Maximum 256 }) -as [byte[]])
```

Copy kết quả vào `application.yml`:

```yaml
app:
  security:
    jwt:
      secret: "PASTE_KẾT_QUẢ_VÀO_ĐÂY"   # ít nhất 64 bytes Base64
      issuer: superapp
      access-token-ttl-minutes: 15
      refresh-token-ttl-days: 14
```

---

## Checklist Tổng Kết

```
□ Bước 1:  build.gradle          — thêm spring-security + jjwt
□ Bước 2:  JwtConfig.java        — @ConfigurationProperties
□ Bước 3:  JwtTokenProvider.java  — generate + validate JWT
□ Bước 4:  CustomUserDetails.java — implements UserDetails
□ Bước 5:  JwtAuthFilter.java    — parse header → set SecurityContext
□ Bước 6:  SecurityConfig.java   — phân quyền URL + bean passwordEncoder
□ Bước 7:  SecurityUtils.java    — helper lấy current userId
□ Bước 8:  Repositories          — Role, RefreshToken, UserSession repos
□ Bước 9:  PermissionEvaluator   — ownership check (USER+OWN)
□ Bước 10: Error Handling        — ErrorCode, BusinessException, GlobalHandler
□ Bước 11: Auth DTOs             — RegisterRequest, LoginRequest, AuthResponse
□ Bước 12: application.yml       — tạo Base64 secret key
```

---

## Test thế nào?

Sau khi code xong, build và chạy app:

```bash
./gradlew bootRun
```

Test bằng curl hoặc Postman:

```bash
# 1. PUBLIC endpoint — phải trả 200
curl http://localhost:8080/actuator/health

# 2. Protected endpoint KHÔNG có token — phải trả 401
curl http://localhost:8080/api/v1/users/me

# 3. Protected endpoint CÓ token — phải trả 200
curl -H "Authorization: Bearer eyJhbG..." http://localhost:8080/api/v1/users/me

# 4. ADMIN endpoint với role USER — phải trả 403
curl -H "Authorization: Bearer <user-token>" http://localhost:8080/api/v1/admin/dashboard
```
