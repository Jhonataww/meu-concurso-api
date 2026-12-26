package br.com.meuconcurso.identidade.application.dto;

import java.time.Instant;
import java.util.Set;

import br.com.meuconcurso.identidade.domain.model.Usuario;
import br.com.meuconcurso.shared.domain.model.Perfil;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class UsuarioDtos {

    private UsuarioDtos() {
    }

    public record CriarUsuarioRequest(
            @NotBlank @Size(max = 150) String nome,
            @NotBlank @Size(min = 3, max = 60) @Pattern(regexp = "^[A-Za-z0-9._-]+$") String login,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String senha,
            @NotEmpty Set<Perfil> perfis) {
    }

    public record AlterarStatusRequest(@NotNull Boolean ativo) {
    }

    public record UsuarioResponse(
            Long id,
            String nome,
            String login,
            String email,
            boolean ativo,
            Set<Perfil> perfis,
            Instant ultimoLogin,
            Instant dataInclusao) {

        public static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getNome(), u.getLogin(), u.getEmail(), u.isAtivo(),
                    u.getPerfis(), u.getUltimoLogin(), u.getDataInclusao());
        }
    }
}
