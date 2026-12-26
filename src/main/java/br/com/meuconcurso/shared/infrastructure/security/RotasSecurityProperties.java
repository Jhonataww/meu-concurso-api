package br.com.meuconcurso.shared.infrastructure.security;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security")
public record RotasSecurityProperties(List<Rota> rotasPublicas, List<Rota> rotas) {

    public RotasSecurityProperties {
        rotasPublicas = rotasPublicas == null ? List.of() : List.copyOf(rotasPublicas);
        rotas = rotas == null ? List.of() : List.copyOf(rotas);
    }

    public record Rota(String padrao, List<String> metodos, List<String> perfis) {

        public Rota {
            metodos = metodos == null ? List.of() : List.copyOf(metodos);
            perfis = perfis == null ? List.of() : List.copyOf(perfis);
        }
    }
}
