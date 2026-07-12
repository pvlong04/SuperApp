package org.example.supperapp.common.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.example.supperapp.common.config.JwtConfig;
import org.example.supperapp.common.exception.BusinessException;
import org.example.supperapp.common.exception.ErrorCode;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@Slf4j
@RequiredArgsConstructor
//@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class JwtTokenProvider {
    private final JwtConfig jwtConfig;
    private SecretKey secretKey;

    //  Convert secret string → SecretKey object 1 lần duy nhất.
    @PostConstruct
    public void init() {
        byte[] keyBytes = Decoders.BASE64.decode(jwtConfig.getSecret());
        secretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    // ===== TẠO ACCESS TOKEN (JWT) =====

    /**
     * @param userId    ID của user (UUID)
     * @param roles     Danh sách role: ["USER", "MERCHANT"]
     * @param sessionId ID session (để track device)
     * @return JWT token string: "eyJhbG..."
     */
    public String generateAccessToken(UUID userId, Set<String> roles, UUID sessionId) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtConfig.getAccessTokenTtlMinutes() * 60000L);

        return Jwts.builder()
                .subject(userId.toString())
                .claim("roles", roles)
                .claim("sessionId", sessionId != null ? sessionId.toString() : null)
                .issuer(jwtConfig.getIssuer())
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(secretKey, Jwts.SIG.HS512)
                .compact();
    }

// ===== TẠO REFRESH TOKEN (random UUID, KHÔNG phải JWT) =====

    /**
     * Refresh token chỉ là random string, hash trước khi lưu DB.
     */
    public String generateRefreshToken() {
        return UUID.randomUUID().toString();
    }

    // ===== VERIFY + PARSE TOKEN =====
    public Claims validateToken(String token) {
        try {
            return Jwts.parser()
                    .requireIssuer(jwtConfig.getIssuer())
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException ex) {
            log.error("JWT invalid: {}", ex.getMessage());
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
    }

    // Lấy userId từ claims
    public UUID getUserId(Claims claims) {
        return UUID.fromString(claims.getSubject());
    }

    // Lấy roles từ claims
    @SuppressWarnings("unchecked")
    public Set<String> getRoles(Claims claims) {
        Object raw = claims.get("roles");
        if (raw instanceof List<?> rolesList) {
            return rolesList.stream()
                    .map(String::valueOf)
                    .collect(Collectors.toSet());
        }
        return Set.of();
    }

    // Lấy sessionId từ claims
    public UUID getSessionId(Claims claims) {
        String sessionId = claims.get("sessionId", String.class);
        return sessionId != null ? UUID.fromString(sessionId) : null;
    }
}