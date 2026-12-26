package br.com.meuconcurso.identidade.application.usecase;

import java.time.Clock;

import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.meuconcurso.identidade.application.dto.UsuarioDtos.CriarUsuarioRequest;
import br.com.meuconcurso.identidade.application.dto.UsuarioDtos.UsuarioResponse;
import br.com.meuconcurso.identidade.domain.model.Usuario;
import br.com.meuconcurso.identidade.domain.repository.RefreshTokenRepository;
import br.com.meuconcurso.identidade.domain.repository.UsuarioRepository;
import br.com.meuconcurso.identidade.domain.service.PoliticaSenha;
import br.com.meuconcurso.shared.application.dto.PaginaResponse;
import br.com.meuconcurso.shared.domain.exception.ConflitoException;
import br.com.meuconcurso.shared.domain.exception.RecursoNaoEncontradoException;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UsuarioService(UsuarioRepository usuarios, RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder, Clock clock) {
        this.usuarios = usuarios;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional
    public UsuarioResponse criar(CriarUsuarioRequest request) {
        String login = Usuario.normalizar(request.login());
        String email = Usuario.normalizar(request.email());
        if (usuarios.existsByLogin(login)) {
            throw new ConflitoException("Já existe um usuário com este login.");
        }
        if (usuarios.existsByEmail(email)) {
            throw new ConflitoException("Já existe um usuário com este e-mail.");
        }
        PoliticaSenha.validar(request.senha());
        Usuario usuario = new Usuario(request.nome(), login, email, passwordEncoder.encode(request.senha()),
                request.perfis());
        return UsuarioResponse.de(usuarios.save(usuario));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscar(Long id) {
        return UsuarioResponse.de(carregar(id));
    }

    @Transactional(readOnly = true)
    public PaginaResponse<UsuarioResponse> listar(Pageable pageable) {
        return PaginaResponse.de(usuarios.findAllBy(pageable), UsuarioResponse::de);
    }

    @Transactional
    public UsuarioResponse alterarStatus(Long id, boolean ativo) {
        Usuario usuario = carregar(id);
        usuario.definirAtivo(ativo);
        if (!ativo) {
            refreshTokens.revogarTodosDoUsuario(id, clock.instant());
        }
        return UsuarioResponse.de(usuario);
    }

    private Usuario carregar(Long id) {
        return usuarios.findWithPerfisById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", id));
    }
}
