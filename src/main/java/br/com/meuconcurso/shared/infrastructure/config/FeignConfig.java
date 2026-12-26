package br.com.meuconcurso.shared.infrastructure.config;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableFeignClients(basePackages = "br.com.meuconcurso")
public class FeignConfig {
}
