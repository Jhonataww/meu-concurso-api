package br.com.meuconcurso.identidade.infrastructure.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.meuconcurso.identidade.application.dto.AuthDtos.EsqueciSenhaRequest;
import br.com.meuconcurso.identidade.application.dto.AuthDtos.LoginRequest;
import br.com.meuconcurso.identidade.application.dto.AuthDtos.RedefinirSenhaRequest;
import br.com.meuconcurso.identidade.application.dto.AuthDtos.RefreshRequest;
import br.com.meuconcurso.identidade.application.dto.AuthDtos.SessaoResponse;
import br.com.meuconcurso.identidade.application.dto.AuthDtos.TokenValidoResponse;
import br.com.meuconcurso.identidade.application.dto.AuthDtos.TrocarSenhaRequest;
import br.com.meuconcurso.identidade.application.dto.AuthDtos.ValidarTokenRequest;
import br.com.meuconcurso.identidade.application.usecase.AutenticacaoService;
import br.com.meuconcurso.identidade.application.usecase.RedefinicaoSenhaService;
import br.com.meuconcurso.shared.infrastructure.security.UsuarioAutenticado;
import jakarta.validation.Valid;

@RestController
@RequestMapping("${app.api.base-path}/auth")
public class AuthController {

    private final AutenticacaoService autenticacao;
    private final RedefinicaoSenhaService redefinicao;
    private final UsuarioAutenticado usuarioAutenticado;

    public AuthController(AutenticacaoService autenticacao, RedefinicaoSenhaService redefinicao,
            UsuarioAutenticado usuarioAutenticado) {
        this.autenticacao = autenticacao;
        this.redefinicao = redefinicao;
        this.usuarioAutenticado = usuarioAutenticado;
    }

    @PostMapping("/login")
    SessaoResponse login(@Valid @RequestBody LoginRequest request) {
        return autenticacao.login(request);
    }

    @PostMapping("/refresh")
    SessaoResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return autenticacao.renovar(request.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@Valid @RequestBody RefreshRequest request) {
        autenticacao.logout(request.refreshToken());
    }

    @PostMapping("/trocar-senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void trocarSenha(@Valid @RequestBody TrocarSenhaRequest request) {
        autenticacao.trocarSenha(usuarioAutenticado.id(), request);
    }

    @PostMapping("/esqueci-senha")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void esqueciSenha(@Valid @RequestBody EsqueciSenhaRequest request) {
        redefinicao.solicitar(request.email());
    }

    @PostMapping("/redefinir-senha/validar")
    TokenValidoResponse validarToken(@Valid @RequestBody ValidarTokenRequest request) {
        return redefinicao.validar(request.token());
    }

    @PostMapping("/redefinir-senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void redefinirSenha(@Valid @RequestBody RedefinirSenhaRequest request) {
        redefinicao.redefinir(request.token(), request.novaSenha());
    }
}
