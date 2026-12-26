package br.com.meuconcurso.identidade.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.meuconcurso.identidade.application.dto.AuthDtos.LoginRequest;
import br.com.meuconcurso.identidade.application.port.EmissorTokenAcesso;
import br.com.meuconcurso.identidade.application.usecase.AutenticacaoService;
import br.com.meuconcurso.identidade.application.usecase.SenhaProperties;
import br.com.meuconcurso.identidade.domain.model.Usuario;
import br.com.meuconcurso.identidade.domain.repository.RefreshTokenRepository;
import br.com.meuconcurso.identidade.domain.repository.UsuarioRepository;
import br.com.meuconcurso.shared.domain.exception.ContaBloqueadaException;
import br.com.meuconcurso.shared.domain.exception.NaoAutenticadoException;
import br.com.meuconcurso.shared.domain.model.Perfil;
import br.com.meuconcurso.shared.infrastructure.security.JwtProperties;

class AutenticacaoServiceTest {

    private final Instant agora = Instant.parse("2026-12-26T12:00:00Z");
    private UsuarioRepository usuarios;
    private RefreshTokenRepository refreshTokens;
    private PasswordEncoder encoder;
    private EmissorTokenAcesso emissor;
    private AutenticacaoService service;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioRepository.class);
        refreshTokens = mock(RefreshTokenRepository.class);
        encoder = mock(PasswordEncoder.class);
        emissor = mock(EmissorTokenAcesso.class);
        when(encoder.encode(anyString())).thenReturn("{bcrypt}x");
        service = new AutenticacaoService(usuarios, refreshTokens, encoder, emissor,
                new JwtProperties("s", "iss", "aud", Duration.ofMinutes(15), Duration.ofDays(7)),
                new SenhaProperties(Duration.ofMinutes(30), 2, Duration.ofMinutes(15)),
                Clock.fixed(agora, ZoneOffset.UTC));
        usuario = new Usuario("Maria", "maria", "maria@x.com", "{bcrypt}hash", EnumSet.of(Perfil.ALUNO));
        when(usuarios.findByLogin("maria")).thenReturn(Optional.of(usuario));
    }

    @Test
    void bloqueiaContaAposLimiteDeFalhas() {
        when(encoder.matches("errada", "{bcrypt}hash")).thenReturn(false);
        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> service.login(new LoginRequest("maria", "errada")))
                    .isInstanceOf(NaoAutenticadoException.class);
        }
        assertThat(usuario.bloqueadoEm(agora)).isTrue();
        assertThat(usuario.getBloqueadoAte()).isEqualTo(agora.plus(Duration.ofMinutes(15)));
        assertThatThrownBy(() -> service.login(new LoginRequest("maria", "qualquer")))
                .isInstanceOf(ContaBloqueadaException.class);
        verify(emissor, never()).emitir(any(), any());
    }

    @Test
    void usuarioInexistenteAindaComparaSenhaParaEvitarDiferencaDeTempo() {
        when(usuarios.findByLogin("ninguem")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.login(new LoginRequest("ninguem", "x")))
                .isInstanceOf(NaoAutenticadoException.class);
        verify(encoder).matches("x", "{bcrypt}x");
    }

    @Test
    void loginBemSucedidoZeraFalhasEEmiteSessao() {
        when(encoder.matches("certa", "{bcrypt}hash")).thenReturn(true);
        when(encoder.matches("errada", "{bcrypt}hash")).thenReturn(false);
        when(emissor.emitir(any(), any())).thenReturn(
                new EmissorTokenAcesso.TokenAcesso("jwt", agora.plus(Duration.ofMinutes(15))));
        assertThatThrownBy(() -> service.login(new LoginRequest("maria", "errada")))
                .isInstanceOf(NaoAutenticadoException.class);

        var sessao = service.login(new LoginRequest("Maria", "certa"));

        assertThat(sessao.accessToken()).isEqualTo("jwt");
        assertThat(sessao.expiresAt()).isEqualTo(agora.plus(Duration.ofMinutes(15)).toEpochMilli());
        assertThat(sessao.refreshToken()).hasSizeGreaterThan(40);
        assertThat(usuario.getFalhasLogin()).isZero();
        verify(refreshTokens).save(any());
    }
}
