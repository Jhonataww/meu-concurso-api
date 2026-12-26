package br.com.meuconcurso.identidade.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.meuconcurso.identidade.application.dto.AuthDtos.LoginRequest;
import br.com.meuconcurso.identidade.application.dto.AuthDtos.SessaoResponse;
import br.com.meuconcurso.identidade.application.dto.AuthDtos.TrocarSenhaRequest;
import br.com.meuconcurso.identidade.application.dto.AuthDtos.UsuarioSessao;
import br.com.meuconcurso.identidade.application.port.EmissorTokenAcesso;
import br.com.meuconcurso.identidade.application.port.EmissorTokenAcesso.TokenAcesso;
import br.com.meuconcurso.identidade.domain.model.RefreshToken;
import br.com.meuconcurso.identidade.domain.model.Usuario;
import br.com.meuconcurso.identidade.domain.repository.RefreshTokenRepository;
import br.com.meuconcurso.identidade.domain.repository.UsuarioRepository;
import br.com.meuconcurso.identidade.domain.service.PoliticaSenha;
import br.com.meuconcurso.identidade.infrastructure.security.TokenOpaco;
import br.com.meuconcurso.shared.domain.exception.ContaBloqueadaException;
import br.com.meuconcurso.shared.domain.exception.NaoAutenticadoException;
import br.com.meuconcurso.shared.domain.exception.RecursoNaoEncontradoException;
import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;
import br.com.meuconcurso.shared.infrastructure.security.JwtProperties;

@Service
@EnableConfigurationProperties(SenhaProperties.class)
public class AutenticacaoService {

    private static final String CREDENCIAIS_INVALIDAS = "Usuário ou senha inválidos.";
    private static final String SESSAO_INVALIDA = "Sessão inválida ou expirada. Faça login novamente.";

    private final UsuarioRepository usuarios;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final EmissorTokenAcesso emissor;
    private final JwtProperties jwtProperties;
    private final SenhaProperties senhaProperties;
    private final Clock clock;
    private final String hashFicticio;

    public AutenticacaoService(UsuarioRepository usuarios, RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder, EmissorTokenAcesso emissor, JwtProperties jwtProperties,
            SenhaProperties senhaProperties, Clock clock) {
        this.usuarios = usuarios;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.emissor = emissor;
        this.jwtProperties = jwtProperties;
        this.senhaProperties = senhaProperties;
        this.clock = clock;
        this.hashFicticio = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional(noRollbackFor = {NaoAutenticadoException.class, ContaBloqueadaException.class})
    public SessaoResponse login(LoginRequest request) {
        Instant agora = clock.instant();
        Usuario usuario = usuarios.findByLogin(Usuario.normalizar(request.username())).orElse(null);
        if (usuario == null) {
            passwordEncoder.matches(request.password(), hashFicticio);
            throw new NaoAutenticadoException(CREDENCIAIS_INVALIDAS);
        }
        if (usuario.bloqueadoEm(agora)) {
            throw new ContaBloqueadaException(
                    "Conta bloqueada temporariamente por excesso de tentativas. Tente novamente mais tarde.");
        }
        if (!passwordEncoder.matches(request.password(), usuario.getSenhaHash()) || !usuario.isAtivo()) {
            if (usuario.isAtivo()) {
                usuario.registrarFalhaLogin(senhaProperties.maxTentativasLogin(),
                        agora.plus(senhaProperties.bloqueioLogin()));
            }
            throw new NaoAutenticadoException(CREDENCIAIS_INVALIDAS);
        }
        usuario.registrarLogin(agora);
        return emitirSessao(usuario, UUID.randomUUID(), agora);
    }

    @Transactional(noRollbackFor = NaoAutenticadoException.class)
    public SessaoResponse renovar(String refreshToken) {
        Instant agora = clock.instant();
        RefreshToken atual = refreshTokens.bloquearPorHash(TokenOpaco.hash(refreshToken))
                .orElseThrow(() -> new NaoAutenticadoException(SESSAO_INVALIDA));
        if (atual.revogado()) {
            refreshTokens.revogarFamilia(atual.getFamilia(), agora);
            throw new NaoAutenticadoException(SESSAO_INVALIDA);
        }
        if (atual.expiradoEm(agora) || !atual.getUsuario().isAtivo()) {
            atual.revogar(agora);
            throw new NaoAutenticadoException(SESSAO_INVALIDA);
        }
        atual.revogar(agora);
        return emitirSessao(atual.getUsuario(), atual.getFamilia(), agora);
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokens.bloquearPorHash(TokenOpaco.hash(refreshToken))
                .ifPresent(t -> refreshTokens.revogarFamilia(t.getFamilia(), clock.instant()));
    }

    @Transactional
    public void trocarSenha(Long idUsuario, TrocarSenhaRequest request) {
        Usuario usuario = usuarios.findById(idUsuario)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", idUsuario));
        if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenhaHash())) {
            throw new RegraNegocioException("A senha atual está incorreta.");
        }
        if (request.senhaAtual().equals(request.novaSenha())) {
            throw new RegraNegocioException("A nova senha deve ser diferente da atual.");
        }
        PoliticaSenha.validar(request.novaSenha());
        Instant agora = clock.instant();
        usuario.alterarSenha(passwordEncoder.encode(request.novaSenha()), agora);
        refreshTokens.revogarTodosDoUsuario(usuario.getId(), agora);
    }

    private SessaoResponse emitirSessao(Usuario usuario, UUID familia, Instant agora) {
        TokenAcesso acesso = emissor.emitir(usuario, agora);
        String refresh = TokenOpaco.gerar();
        Instant expiracaoRefresh = agora.plus(jwtProperties.refreshTokenValidade());
        refreshTokens.save(new RefreshToken(usuario, TokenOpaco.hash(refresh), familia, expiracaoRefresh));
        return new SessaoResponse(
                acesso.valor(),
                refresh,
                "Bearer",
                acesso.expiraEm().toEpochMilli(),
                jwtProperties.accessTokenValidade().toSeconds(),
                expiracaoRefresh,
                new UsuarioSessao(String.valueOf(usuario.getId()), usuario.getNome(), usuario.getLogin(),
                        usuario.getEmail(), usuario.getPerfis()));
    }
}
