package br.com.meuconcurso.shared.infrastructure.security;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import br.com.meuconcurso.shared.domain.exception.AcessoNegadoException;
import br.com.meuconcurso.shared.domain.exception.NaoAutenticadoException;
import br.com.meuconcurso.shared.domain.model.Perfil;

@Component
public class UsuarioAutenticado {

    public Long id() {
        return idOpcional().orElseThrow(() -> new NaoAutenticadoException("Usuário não autenticado."));
    }

    public Optional<Long> idOpcional() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao != null && autenticacao.getPrincipal() instanceof Jwt jwt) {
            return Optional.of(Long.valueOf(jwt.getSubject()));
        }
        return Optional.empty();
    }

    public boolean possuiAlgumPerfil(Perfil... perfis) {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null) {
            return false;
        }
        return autenticacao.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> Arrays.stream(perfis).anyMatch(p -> p.authority().equals(a)));
    }

    public boolean ehEquipePedagogica() {
        return possuiAlgumPerfil(Perfil.ADMIN, Perfil.PROFESSOR);
    }

    public void exigirAutoria(Long idAutor) {
        if (possuiAlgumPerfil(Perfil.ADMIN)) {
            return;
        }
        if (!Objects.equals(idAutor, id())) {
            throw new AcessoNegadoException("Somente o autor ou um administrador pode alterar ou excluir este registro.");
        }
    }
}
