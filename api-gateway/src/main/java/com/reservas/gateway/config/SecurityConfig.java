package com.reservas.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public ReactiveJwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.secret-key}") String secret) {

        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        MacAlgorithm algorithm = macAlgorithmFor(keyBytes.length);
        SecretKeySpec secretKey = new SecretKeySpec(keyBytes, algorithm.getName());

        return NimbusReactiveJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(algorithm)
                .build();
    }

    private MacAlgorithm macAlgorithmFor(int keyByteLength) {
        int bits = keyByteLength * 8;
        if (bits >= 512) return MacAlgorithm.HS512;
        if (bits >= 384) return MacAlgorithm.HS384;
        if (bits >= 256) return MacAlgorithm.HS256;
        throw new IllegalStateException("JWT_SECRET debe tener al menos 256 bits (32 caracteres)");
    }

    @Bean
    public SecurityWebFilterChain filterChain(ServerHttpSecurity http) {
        http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers("/api/v1/auth/**").permitAll()
                        .pathMatchers("/actuator/health").permitAll()
                        .anyExchange().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> {}));

        return http.build();
    }
}