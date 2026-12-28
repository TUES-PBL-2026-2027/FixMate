package com.fixmate.presentation;

import java.util.Objects;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final JwtAuthenticationInterceptor jwtAuthenticationInterceptor;

    public WebConfig(JwtAuthenticationInterceptor jwtAuthenticationInterceptor) {
        this.jwtAuthenticationInterceptor = Objects.requireNonNull(
                jwtAuthenticationInterceptor,
                "jwtAuthenticationInterceptor must not be null"
        );
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtAuthenticationInterceptor)
                .addPathPatterns(
                        "/api/auth/me",
                        "/api/users",
                        "/api/users/**",
                        "/api/devices",
                        "/api/devices/**",
                        "/api/chat",
                        "/api/chat/**",
                        "/api/appointments",
                        "/api/appointments/**"
                );
    }
}
