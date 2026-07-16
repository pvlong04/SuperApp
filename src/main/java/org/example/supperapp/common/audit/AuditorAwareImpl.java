package org.example.supperapp.common.audit;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * JPA Auditing configuration.
 * Provides AuditorAware implementation for @CreatedBy / @LastModifiedBy.
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorProvider")
public class AuditorAwareImpl {

    @Bean
    public AuditorAware<String> auditorProvider() {
        // TODO: integrate with SecurityContext to return authenticated user
        return () -> java.util.Optional.of("system");
    }
}