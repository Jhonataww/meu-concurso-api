package br.com.meuconcurso.shared.infrastructure.security;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        String secret,
        String issuer,
        String audience,
        Duration accessTokenValidade,
        Duration refreshTokenValidade) {
}
