package br.com.meuconcurso.shared.infrastructure.security;

import java.util.List;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import jakarta.servlet.DispatcherType;

@Configuration
@EnableConfigurationProperties({RotasSecurityProperties.class, JwtProperties.class, CorsProperties.class})
public class SecurityConfig {

    static final String CLAIM_PERFIS = "roles";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, RotasSecurityProperties rotas,
            RespostaErroSeguranca respostaErro) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> { })
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h.contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'")))
                .authorizeHttpRequests(auth -> {
                    auth.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
                    rotas.rotasPublicas().forEach(rota -> aplicar(auth, rota, true));
                    rotas.rotas().forEach(rota -> aplicar(auth, rota, false));
                    auth.anyRequest().authenticated();
                })
                .oauth2ResourceServer(rs -> rs
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(conversorAutenticacao()))
                        .authenticationEntryPoint(respostaErro)
                        .accessDeniedHandler(respostaErro))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(respostaErro)
                        .accessDeniedHandler(respostaErro));
        return http.build();
    }

    private static void aplicar(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth,
            RotasSecurityProperties.Rota rota, boolean publica) {
        String[] perfis = rota.perfis().stream().map(String::toUpperCase).toArray(String[]::new);
        if (rota.metodos().isEmpty()) {
            autorizar(auth.requestMatchers(rota.padrao()), publica, perfis);
            return;
        }
        for (String metodo : rota.metodos()) {
            autorizar(auth.requestMatchers(HttpMethod.valueOf(metodo.toUpperCase()), rota.padrao()), publica, perfis);
        }
    }

    private static void autorizar(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizedUrl url,
            boolean publica, String[] perfis) {
        if (publica) {
            url.permitAll();
        } else if (perfis.length == 0) {
            url.authenticated();
        } else {
            url.hasAnyRole(perfis);
        }
    }

    private static JwtAuthenticationConverter conversorAutenticacao() {
        JwtGrantedAuthoritiesConverter perfis = new JwtGrantedAuthoritiesConverter();
        perfis.setAuthoritiesClaimName(CLAIM_PERFIS);
        perfis.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(perfis);
        return conversor;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(CorsProperties cors) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(cors.allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
