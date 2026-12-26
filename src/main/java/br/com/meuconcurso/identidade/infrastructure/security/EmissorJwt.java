package br.com.meuconcurso.identidade.infrastructure.security;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import br.com.meuconcurso.identidade.application.port.EmissorTokenAcesso;
import br.com.meuconcurso.identidade.domain.model.Usuario;
import br.com.meuconcurso.shared.domain.model.Perfil;
import br.com.meuconcurso.shared.infrastructure.security.JwtProperties;

@Component
public class EmissorJwt implements EmissorTokenAcesso {

    private final JwtEncoder encoder;
    private final JwtProperties propriedades;

    public EmissorJwt(JwtEncoder encoder, JwtProperties propriedades) {
        this.encoder = encoder;
        this.propriedades = propriedades;
    }

    @Override
    public TokenAcesso emitir(Usuario usuario, Instant agora) {
        Instant expiracao = agora.plus(propriedades.accessTokenValidade());
        List<String> perfis = usuario.getPerfis().stream().map(Perfil::name).sorted().toList();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .issuer(propriedades.issuer())
                .audience(List.of(propriedades.audience()))
                .subject(String.valueOf(usuario.getId()))
                .issuedAt(agora)
                .notBefore(agora)
                .expiresAt(expiracao)
                .claim("username", usuario.getLogin())
                .claim("name", usuario.getNome())
                .claim("roles", perfis)
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        String valor = encoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
        return new TokenAcesso(valor, expiracao);
    }
}
