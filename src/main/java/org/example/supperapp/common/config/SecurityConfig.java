package org.example.supperapp.common.config;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.example.supperapp.common.dto.ApiResponse;
import org.example.supperapp.common.exception.ErrorCode;
import org.example.supperapp.common.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import com.fasterxml.jackson.databind.ObjectMapper; // ✅ ĐÚNG

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
public class SecurityConfig {
    JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * API không cần đăng nhập - cho MỌI HTTP method
     */
    public static final String[] PUBLIC_URLS = {
            "/auth/register",
            "/auth/login",
            "/auth/login/**",
            "/auth/refresh-token",
            "/auth/verify-email/**",
            "/auth/reset-password/**",
            "/auth/forgot-password/**",
            "/auth/otp/**",
            "/auth/oauth/**",
            "/api/test/**",
            "/admin/auth/login",
            "/actuator/health",
            "/actuator/info"
    };

    /**
     * API chỉ public cho GET (xem thông tin), các method khác vẫn cần auth
     */
    public static final String[] PUBLIC_GET_URLS = {
            "/catalog/categories/**",
            "/catalog/products/**",
            "/catalog/brands/**",
            "/search/products/**",
            "/search/suggest/**",
            "/search/trending/**",
            "/delivery/food/restaurants/**",
            "/bank_accounts/support-banks"
    };

    /**
     * Webhook từ bên thứ 3 (payment gateway) - không có JWT, tự verify signature riêng
     */
    public static final String[] WEBHOOK_URLS = {
            "/webhook/psp/**"
    };

    /**
     * Websocket handshake - JWT truyền qua query param, xử lý riêng ở WsHandshakeInterceptor
     */
    public static final String[] WEBSOCKET_URLS = {
            "/ws/**"
    };

    public static final String[] ADMIN_ONLY_URLS = {
            "/admin/**",
            "/actuator/**"
    };

    public static final String[] MERCHANT_ONLY_URLS = {
            "/sellers/**",
            "/restaurant/**"
    };

    public static final String[] DRIVER_ONLY_URLS = {
            "/driver/**"
    };


    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                PUBLIC_URLS
                        ).permitAll()

                        .requestMatchers(HttpMethod.GET,
                                PUBLIC_GET_URLS
                        ).permitAll()

                        .requestMatchers(
                                WEBHOOK_URLS
                        ).permitAll()

                        .requestMatchers(
                                WEBSOCKET_URLS
                        ).permitAll()

                        .requestMatchers(ADMIN_ONLY_URLS).hasRole("ADMIN")

                        // Cho phép user thường (chưa có role liên quan) gọi API đăng ký trở thành seller,diver, restaurant
                        .requestMatchers(HttpMethod.POST, "/sellers/register").authenticated()
                        .requestMatchers(HttpMethod.POST, "/driver/register").authenticated()
                        .requestMatchers(HttpMethod.POST, "/restaurant/register").authenticated()

                        .requestMatchers(MERCHANT_ONLY_URLS).hasRole("MERCHANT")


                        .requestMatchers(DRIVER_ONLY_URLS).hasRole("DRIVER")

                        .anyRequest().authenticated()

                )
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, authException) -> {
                            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);

                            ApiResponse<?> response = new ApiResponse<>(
                                    false,
                                    ErrorCode.UNAUTHORIZED.getCode(),
                                    ErrorCode.UNAUTHORIZED.getMessage(),
                                    null
                            );
                            new ObjectMapper().writeValue(res.getOutputStream(), response);
                        })

                        .accessDeniedHandler((req, res, authException) -> {
                            res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);

                            ApiResponse<?> response = new ApiResponse<>(
                                    false,
                                    ErrorCode.FORBIDDEN.getCode(),
                                    ErrorCode.FORBIDDEN.getMessage(),
                                    null
                            );
                            new ObjectMapper().writeValue(res.getOutputStream(), response);
                        })
                )
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}