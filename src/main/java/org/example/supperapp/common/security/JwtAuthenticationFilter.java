package org.example.supperapp.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.example.supperapp.common.exception.BusinessException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.util.Set;
import java.util.UUID;

@Component
@AllArgsConstructor
@Builder
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    JwtTokenProvider jwtTokenProvider;

    @Override
    protected void doFilterInternal(HttpServletRequest req,
                                                    HttpServletResponse res,
                                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            String token = extractTokenFormHeader(req);

            if (token == null) {
                filterChain.doFilter(req, res);
                return;
            }

            Claims claims = jwtTokenProvider.validateToken(token);
            UUID userId = jwtTokenProvider.getUserId(claims);
            Set<String> roles = jwtTokenProvider.getRoles(claims);
            UUID sessionId = jwtTokenProvider.getSessionId(claims);

            CustomUserDetails userDetails = CustomUserDetails.builder()
                    .userId(userId)
                    .roles(roles)
                    .sessionId(sessionId)
                    .build();

            UsernamePasswordAuthenticationToken authenToken = new UsernamePasswordAuthenticationToken(
                    userDetails,
                    null,
                    userDetails.getAuthorities()
            );

            authenToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(req));

            SecurityContextHolder.getContext().setAuthentication(authenToken);
        } catch (JwtException e) {
            log.debug("Invalid JWT token {}", e.getMessage());
        }
        
        filterChain.doFilter(req, res);
    }

    public String extractTokenFormHeader(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        } else {
            return null;
        }
    }
}