package br.com.meuconcurso.identidade.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.meuconcurso.identidade.application.dto.AuthDtos.TokenValidoResponse;
import br.com.meuconcurso.identidade.application.port.NotificadorRedefinicaoSenha;
import br.com.meuconcurso.identidade.domain.model.TokenRedefinicaoSenha;
import br.com.meuconcurso.identidade.domain.model.Usuario;
import br.com.meuconcurso.identidade.domain.repository.RefreshTokenRepository;
import br.com.meuconcurso.identidade.domain.repository.TokenRedefinicaoSenhaRepository;
import br.com.meuconcurso.identidade.domain.repository.UsuarioRepository;
import br.com.meuconcurso.identidade.domain.service.PoliticaSenha;
import br.com.meuconcurso.identidade.infrastructure.security.TokenOpaco;
import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;

@Service
public class RedefinicaoSenhaService {

    private static final String TOKEN_INVALIDO = "Código de redefinição inválido ou expirado.";

    private final UsuarioRepository usuarios;
    private final TokenRedefinicaoSenhaRepository tokens;
    private final RefreshTokenRepository refreshTokens;
    private final NotificadorRedefinicaoSenha notificador;
    private final PasswordEncoder passwordEncoder;
    private final SenhaProperties propriedades;
    private final TransactionTemplate transacao;
    private final Clock clock;

    public RedefinicaoSenhaService(UsuarioRepository usuarios, TokenRedefinicaoSenhaRepository tokens,
            RefreshTokenRepository refreshTokens, NotificadorRedefinicaoSenha notificador,
            PasswordEncoder passwordEncoder, SenhaProperties propriedades, TransactionTemplate transacao,
            Clock clock) {
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.refreshTokens = refreshTokens;
        this.notificador = notificador;
        this.passwordEncoder = passwordEncoder;
        this.propriedades = propriedades;
        this.transacao = transacao;
        this.clock = clock;
    }

    public void solicitar(String email) {
        Instant agora = clock.instant();
        Instant expiracao = agora.plus(propriedades.tokenRedefinicaoValidade());
        String token = TokenOpaco.gerar();
        Optional<Usuario> usuario = transacao.execute(status -> {
            Optional<Usuario> encontrado = usuarios.findByEmailAndAtivoTrue(Usuario.normalizar(email));
            encontrado.ifPresent(u -> {
                tokens.removerPendentesDoUsuario(u.getId());
                tokens.save(new TokenRedefinicaoSenha(u, TokenOpaco.hash(token), expiracao));
            });
            return encontrado;
        });
        if (usuario != null) {
            usuario.ifPresent(u -> notificador.enviar(u, token, expiracao));
        }
    }

    @Transactional(readOnly = true)
    public TokenValidoResponse validar(String token) {
        TokenRedefinicaoSenha encontrado = buscarValido(token);
        return new TokenValidoResponse(true, encontrado.getExpiracao());
    }

    @Transactional
    public void redefinir(String token, String novaSenha) {
        TokenRedefinicaoSenha encontrado = buscarValido(token);
        PoliticaSenha.validar(novaSenha);
        Instant agora = clock.instant();
        Usuario usuario = encontrado.getUsuario();
        usuario.alterarSenha(passwordEncoder.encode(novaSenha), agora);
        encontrado.utilizar(agora);
        refreshTokens.revogarTodosDoUsuario(usuario.getId(), agora);
    }

    private TokenRedefinicaoSenha buscarValido(String token) {
        return tokens.findByTokenHash(TokenOpaco.hash(token))
                .filter(t -> t.validoEm(clock.instant()) && t.getUsuario().isAtivo())
                .orElseThrow(() -> new RegraNegocioException(TOKEN_INVALIDO));
    }
}
