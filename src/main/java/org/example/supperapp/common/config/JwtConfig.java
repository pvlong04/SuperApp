package org.example.supperapp.common.config;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app.security.jwt")
@Getter
@Setter
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class JwtConfig {
    String secret;
    String issuer;
    int accessTokenTtlMinutes;
    int refreshTokenTtlDays;
}