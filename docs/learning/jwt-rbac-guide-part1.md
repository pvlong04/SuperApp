# 📚 Hướng Dẫn JWT & Phân Quyền RBAC — Phần 1: Lý Thuyết Nền Tảng

> **Dành cho người mới** — Giải thích từng khái niệm từ gốc, có ví dụ thực tế.

---

## Mục Lục Toàn Bộ (3 phần)

| Phần | Nội dung | File |
|------|----------|------|
| **Phần 1** (file này) | Lý thuyết nền tảng — hiểu JWT, Spring Security, RBAC |  |
| **Phần 2** | Hướng dẫn code từng file — step by step |  |
| **Phần 3** | Phân quyền nâng cao + Testing |  |

---

## 1. Authentication vs Authorization — Phân biệt 2 khái niệm

### 1.1 Authentication (Xác thực) = "Bạn là AI?"

```
Ví dụ đời thực:
  Bạn đến ngân hàng → nhân viên yêu cầu CMND → xác nhận bạn là Nguyễn Văn A
  
Trong app:
  User gửi email + password → Server kiểm tra → Xác nhận đây là user #123
```

### 1.2 Authorization (Phân quyền) = "Bạn được làm gì?"

```
Ví dụ đời thực:
  Bạn là nhân viên (authentication ✅) → nhưng chỉ trưởng phòng mới được duyệt chi
  
Trong app:
  User #123 có role USER → chỉ được xem sản phẩm, không được vào admin dashboard
  User #456 có role ADMIN → được vào admin dashboard
```

### 1.3 Trong SuperApp, chúng ta có 6 cấp phân quyền:

```
┌─────────────────────────────────────────────────────────────────┐
│  Level         │ Nghĩa                                        │
├─────────────────────────────────────────────────────────────────┤
│  PUBLIC        │ Ai cũng vào được (xem sản phẩm, đăng ký)     │
│  USER          │ Phải đăng nhập (có JWT token hợp lệ)         │
│  USER+OWN      │ Đăng nhập + phải là chủ sở hữu resource     │
│  MERCHANT      │ Phải có role MERCHANT                        │
│  DRIVER        │ Phải có role DRIVER                          │
│  ADMIN         │ Phải có role ADMIN                           │
└─────────────────────────────────────────────────────────────────┘
```

---

## 2. JWT Token — Là gì? Hoạt động thế nào?

### 2.1 Vấn đề: Tại sao cần JWT?

```
❌ Cách cũ (Session-based):
  Login → Server tạo session, lưu vào RAM → gửi session_id về cookie
  Mỗi request → gửi cookie → server tìm session trong RAM
  
  Vấn đề: Server phải nhớ TẤT CẢ sessions → tốn RAM, khó scale

✅ Cách mới (JWT-based / Stateless):
  Login → Server tạo JWT token (chứa thông tin user) → gửi về client
  Mỗi request → gửi token trong header → server VERIFY chữ ký, KHÔNG cần lưu gì
  
  Ưu điểm: Server không cần nhớ gì → dễ scale, nhiều server đều đọc được
```

### 2.2 Cấu trúc JWT Token

JWT gồm **3 phần**, ngăn cách bởi dấu chấm (`.`):

```
eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c2VyLTEyMyIsInJvbGVzIjpbIlVTRVIiXX0.abc123signature
├────── HEADER ───────┤├──────────── PAYLOAD ──────────────────────┤├── SIGNATURE ──┤
```

**Phần 1 — HEADER** (thuật toán mã hóa):
```json
{
  "alg": "HS256",     // Thuật toán: HMAC-SHA256
  "typ": "JWT"        // Loại token
}
```

**Phần 2 — PAYLOAD** (dữ liệu, gọi là "Claims"):
```json
{
  "sub": "550e8400-e29b-41d4-a716-446655440000",  // Subject = userId
  "roles": ["USER", "MERCHANT"],                    // Roles của user
  "sid": "660e8400-e29b-41d4-a716-446655440001",  // Session ID
  "iss": "superapp",                                // Issuer (ai tạo token)
  "iat": 1718000000,                                // Issued At (lúc tạo)
  "exp": 1718000900                                 // Expires At (lúc hết hạn)
}
```

**Phần 3 — SIGNATURE** (chữ ký số):
```
HMAC-SHA256(
  base64(header) + "." + base64(payload),
  SECRET_KEY    ← chỉ server biết, không ai giả mạo được
)
```

### 2.3 Tại sao JWT an toàn?

```
Hacker đọc được payload? → Có, nhưng KHÔNG SỬA ĐƯỢC
  Vì nếu sửa payload → chữ ký sẽ KHÔNG KHỚP → server reject

Hacker tự tạo token?    → KHÔNG ĐƯỢC
  Vì không biết SECRET_KEY → không tạo được chữ ký hợp lệ

⚠️ LƯU Ý: JWT KHÔNG mã hóa payload (ai cũng đọc được)
  → KHÔNG đặt password, số thẻ vào JWT
  → Chỉ đặt: userId, roles, expiry
```

### 2.4 Access Token vs Refresh Token

```
┌──────────────────────────────────────────────────────────────┐
│              ACCESS TOKEN                                    │
│  • JWT format (có chữ ký)                                   │
│  • Sống NGẮN: 15 phút                                      │
│  • Gửi trong header mỗi request                            │
│  • Nếu bị lộ → hacker chỉ dùng được 15 phút               │
├──────────────────────────────────────────────────────────────┤
│              REFRESH TOKEN                                   │
│  • Random UUID string (KHÔNG phải JWT)                      │
│  • Sống DÀI: 14 ngày                                       │
│  • Lưu hash trong DB (bảng refresh_tokens)                  │
│  • Dùng để XIN access token mới khi access token hết hạn   │
│  • Mỗi lần dùng → tạo refresh token MỚI, xoá cũ (rotate)  │
└──────────────────────────────────────────────────────────────┘
```

**Flow chi tiết:**
```
Bước 1: User login → Server trả {accessToken, refreshToken}
Bước 2: User gọi API → gửi accessToken trong header
Bước 3: 15 phút sau → accessToken hết hạn → Server trả 401
Bước 4: Client gửi refreshToken → Server verify → trả accessToken MỚI
Bước 5: Lặp lại bước 2-4 trong 14 ngày
Bước 6: 14 ngày sau → refreshToken hết hạn → User phải login lại
```

---

## 3. RBAC — Role-Based Access Control

### 3.1 Mô hình RBAC trong SuperApp

```
         ┌─────────┐
         │  USER    │ ← Entity chính (bảng users)
         └────┬────┘
              │ (N:N qua bảng user_roles)
              ▼
         ┌─────────┐
         │  ROLE    │ ← 4 roles: USER, MERCHANT, DRIVER, ADMIN
         └────┬────┘
              │ (N:N qua bảng role_permissions)
              ▼
       ┌────────────┐
       │ PERMISSION  │ ← Quyền cụ thể: "product:create", "order:read"
       └────────────┘
```

### 3.2 Ví dụ cụ thể trong DB

```sql
-- User "Nguyễn Văn A" có 2 roles: USER + MERCHANT
users:        id=aaa, email="a@gmail.com"
roles:        id=111 name="USER"  |  id=222 name="MERCHANT"
user_roles:   (aaa, 111)          |  (aaa, 222)

-- Role MERCHANT có permissions:
permissions:      id=p1 code="product:create"  |  id=p2 code="product:update"
role_permissions: (222, p1)                    |  (222, p2)

-- Kết quả: User A được tạo và sửa sản phẩm ✅
--          User A KHÔNG được vào admin dashboard ❌ (vì không có role ADMIN)
```

### 3.3 Ownership Check (USER+OWN)

```
Tình huống:
  User A tạo address id=addr-1
  User B cố gắng sửa address id=addr-1

  → Cả A và B đều có role USER ✅
  → Nhưng chỉ A là CHỦ SỞ HỮU addr-1
  → B bị chặn với 403 Forbidden

Code check:
  1. Lấy currentUserId từ JWT token
  2. Query DB: SELECT * FROM addresses WHERE id = addr-1
  3. So sánh: address.userId == currentUserId ?
     → Có → cho phép
     → Không → 403
```

---

## 4. Spring Security — Kiến trúc tổng quan

### 4.1 Spring Security là gì?

Spring Security là một **chuỗi bộ lọc** (Filter Chain) xử lý TRƯỚC khi request tới Controller:

```
Client Request
     │
     ▼
┌─────────────────────────────────────────────────┐
│              SPRING SECURITY FILTER CHAIN        │
│                                                  │
│  ┌──────────────┐                               │
│  │ CorsFilter   │ ← Cho phép cross-origin?      │
│  └──────┬───────┘                               │
│         ▼                                        │
│  ┌──────────────────────┐                       │
│  │ JwtAuthFilter (CUSTOM)│ ← Parse JWT token    │
│  └──────┬───────────────┘                       │
│         ▼                                        │
│  ┌──────────────────────────┐                   │
│  │ AuthorizationFilter      │ ← Check role/perm │
│  └──────┬───────────────────┘                   │
│         ▼                                        │
│  ┌──────────────────────────┐                   │
│  │ ExceptionTranslation     │ ← 401/403 errors  │
│  └──────┬───────────────────┘                   │
│         │                                        │
└─────────┼────────────────────────────────────────┘
          ▼
   ┌──────────────┐
   │  Controller   │ ← Code của bạn
   └──────────────┘
```

### 4.2 Các class quan trọng bạn cần biết

```
┌───────────────────────────────────────────────────────────────────┐
│  CLASS                    │ VAI TRÒ                              │
├───────────────────────────────────────────────────────────────────┤
│  SecurityConfig           │ Cấu hình: endpoint nào cần auth?    │
│  JwtAuthenticationFilter  │ Đọc token từ header, verify, set    │
│                           │ SecurityContext                      │
│  JwtTokenProvider         │ Tạo token + parse token              │
│  CustomUserDetails        │ Object chứa info user cho Security  │
│  CustomPermissionEvaluator│ Check ownership (USER+OWN)          │
│  SecurityContextHolder    │ Nơi lưu user hiện tại (thread-local)│
└───────────────────────────────────────────────────────────────────┘
```

### 4.3 SecurityContext — Hiểu rõ khái niệm

```java
// SecurityContext = "Túi đựng thông tin user đang đăng nhập"
// Mỗi request có 1 SecurityContext riêng (thread-local)

// JwtAuthFilter SET vào:
SecurityContextHolder.getContext().setAuthentication(authToken);

// Controller GET ra:
Authentication auth = SecurityContextHolder.getContext().getAuthentication();
CustomUserDetails user = (CustomUserDetails) auth.getPrincipal();
UUID userId = user.getUserId();  // → dùng userId để query DB
```

---

## 5. Thư viện JJWT — Cách sử dụng

### 5.1 Dependencies (3 jar files)

```groovy
implementation 'io.jsonwebtoken:jjwt-api:0.12.6'      // Interface (compile)
runtimeOnly   'io.jsonwebtoken:jjwt-impl:0.12.6'      // Implementation (runtime)
runtimeOnly   'io.jsonwebtoken:jjwt-jackson:0.12.6'   // JSON serializer (runtime)
```

**Tại sao chia 3?** → Tách interface vs implementation (Clean Architecture). Code của bạn chỉ dùng `jjwt-api`, phần còn lại tự load lúc chạy.

### 5.2 Tạo SecretKey từ String

```java
// Secret trong application.yml: "change-me-to-very-long-random-secret..."
// JJWT cần object SecretKey, không phải String

// Cách convert:
byte[] keyBytes = Decoders.BASE64.decode(secretString);
SecretKey key = Keys.hmacShaKeyFor(keyBytes);

// ⚠️ Secret phải >= 32 bytes (256 bits) cho HS256
// Nếu secret ngắn quá → JJWT sẽ throw WeakKeyException
```

### 5.3 Tạo JWT Token

```java
String token = Jwts.builder()
    .subject(userId.toString())              // "sub" claim = userId
    .claim("roles", List.of("USER"))         // custom claim
    .claim("sid", sessionId.toString())      // session id
    .issuer("superapp")                      // "iss" claim
    .issuedAt(new Date())                    // "iat" claim
    .expiration(new Date(now + 15 * 60000))  // "exp" = now + 15 phút
    .signWith(secretKey)                     // Ký bằng secret key
    .compact();                              // → chuỗi "eyJ..."

// compact() trả về chuỗi JWT hoàn chỉnh: header.payload.signature
```

### 5.4 Parse & Verify Token

```java
try {
    Claims claims = Jwts.parser()
        .verifyWith(secretKey)               // Dùng cùng key để verify
        .build()
        .parseSignedClaims(token)            // Parse + verify signature + expiry
        .getPayload();                       // Lấy payload (claims)

    String userId = claims.getSubject();     // Lấy "sub"
    List<String> roles = claims.get("roles", List.class);  // Lấy "roles"
    
} catch (ExpiredJwtException e) {
    // Token hết hạn (exp < now)
} catch (JwtException e) {
    // Token không hợp lệ (sai chữ ký, sai format...)
}
```

---

## 6. BCrypt — Mã hoá Password

### 6.1 Tại sao không lưu plain text password?

```
❌ Lưu plain text: password = "abc123"
   → DB bị hack → hacker có TẤT CẢ password

✅ Lưu hash: password_hash = "$2a$10$N9qo8uLO..."
   → DB bị hack → hacker chỉ có hash → KHÔNG reverse được
```

### 6.2 BCrypt trong Spring Security

```java
// Spring Security cung cấp sẵn BCryptPasswordEncoder

// Khai báo Bean:
@Bean
PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();  // Dùng BCrypt, strength mặc định = 10
}

// Khi REGISTER — hash password trước khi lưu DB:
String rawPassword = "abc123";
String hashed = passwordEncoder.encode(rawPassword);
// → "$2a$10$N9qo8uLOkS..." (mỗi lần hash ra kết quả KHÁC nhau vì có salt)
user.setPasswordHash(hashed);
userRepository.save(user);

// Khi LOGIN — so sánh:
boolean matches = passwordEncoder.matches(rawPassword, user.getPasswordHash());
// matches() tự tách salt từ hash → hash lại → so sánh
// → true = đúng password
// → false = sai password
```

---

## 7. Tóm tắt Flow Đầy Đủ

### 7.1 Registration Flow

```
Client                          Server
  │                               │
  │  POST /register               │
  │  {email, phone, password}     │
  │ ─────────────────────────────>│
  │                               │  1. Validate input (email format, phone format)
  │                               │  2. Check duplicate email/phone trong DB
  │                               │  3. Hash password bằng BCrypt
  │                               │  4. Tạo User entity, set role = USER (default)
  │                               │  5. Save vào DB
  │                               │  6. Tạo Access Token (JWT) + Refresh Token (UUID)
  │                               │  7. Save RefreshToken hash vào DB
  │  {accessToken, refreshToken}  │
  │ <─────────────────────────────│
```

### 7.2 Login Flow

```
Client                          Server
  │                               │
  │  POST /login                  │
  │  {email, password}            │
  │ ─────────────────────────────>│
  │                               │  1. Tìm user bằng email (hoặc phone)
  │                               │  2. Không tìm thấy → 401 "Invalid credentials"
  │                               │  3. BCrypt.matches(password, hash)
  │                               │     → Sai → 401 "Invalid credentials"
  │                               │  4. Check user.status != BANNED
  │                               │  5. Lấy roles từ user_roles + roles tables
  │                               │  6. Tạo UserSession (device, IP)
  │                               │  7. Tạo Access Token + Refresh Token
  │                               │  8. Save RefreshToken hash + Session vào DB
  │  {accessToken, refreshToken,  │
  │   expiresIn: 900}             │
  │ <─────────────────────────────│
```

### 7.3 Authenticated Request Flow

```
Client                          Server
  │                               │
  │  GET /users/me                │
  │  Header: Authorization:       │
  │    Bearer eyJhbG...           │
  │ ─────────────────────────────>│
  │                               │
  │              ┌─ JwtAuthFilter ─────────────────────────────┐
  │              │ 1. Lấy token từ header "Authorization"      │
  │              │ 2. Bỏ prefix "Bearer " → còn token string   │
  │              │ 3. JwtTokenProvider.validateAndParse(token)  │
  │              │    → OK → lấy userId, roles                 │
  │              │    → Fail → bỏ qua (SecurityContext rỗng)   │
  │              │ 4. Tạo CustomUserDetails(userId, roles)     │
  │              │ 5. Set vào SecurityContextHolder             │
  │              └─────────────────────────────────────────────┘
  │                               │
  │              ┌─ SecurityConfig ────────────────────────────┐
  │              │ Check: /users/me → cần authenticated()      │
  │              │ SecurityContext có user? → ✅ Cho phép       │
  │              │                          → ❌ 401 Unauthorized│
  │              └─────────────────────────────────────────────┘
  │                               │
  │              ┌─ Controller ───────────────────────────────┐
  │              │ UUID userId = SecurityUtils.getCurrentId() │
  │              │ User user = userService.findById(userId)   │
  │              └─────────────────────────────────────────────┘
  │                               │
  │  {id, email, roles: ["USER"]} │
  │ <─────────────────────────────│
```

### 7.4 Refresh Token Flow

```
Client                          Server
  │                               │
  │  (Access token hết hạn)       │
  │  GET /users/me → 401          │
  │                               │
  │  POST /refresh-token          │
  │  {refreshToken: "uuid-xxx"}   │
  │ ─────────────────────────────>│
  │                               │  1. Hash refreshToken → tìm trong DB
  │                               │  2. Không tìm thấy → 401
  │                               │  3. Check revoked? → true → 401
  │                               │  4. Check expiresAt > now? → false → 401
  │                               │  5. Revoke token cũ (set revoked=true)
  │                               │  6. Tạo Access Token MỚI + Refresh Token MỚI
  │                               │  7. Save refresh token mới vào DB
  │  {accessToken, refreshToken}  │  ← Token rotation: cũ bị vô hiệu
  │ <─────────────────────────────│
```

---

> **Tiếp theo:** Xem [Phần 2 — Hướng dẫn code từng file](jwt-rbac-guide-part2.md) để bắt đầu implement!
