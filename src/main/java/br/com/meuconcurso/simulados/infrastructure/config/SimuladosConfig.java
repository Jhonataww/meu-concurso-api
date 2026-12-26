package br.com.meuconcurso.simulados.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.meuconcurso.simulados.domain.service.PontuacaoIntegral;
import br.com.meuconcurso.simulados.domain.service.RegraPontuacao;

@Configuration
public class SimuladosConfig {

    @Bean
    RegraPontuacao regraPontuacao() {
        return new PontuacaoIntegral();
    }
}
