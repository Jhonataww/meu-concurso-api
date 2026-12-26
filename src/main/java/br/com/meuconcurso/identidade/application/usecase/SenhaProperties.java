package br.com.meuconcurso.identidade.application.usecase;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.senha")
public record SenhaProperties(
        Duration tokenRedefinicaoValidade,
        int maxTentativasLogin,
        Duration bloqueioLogin) {
}
