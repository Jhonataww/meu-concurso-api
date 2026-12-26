package br.com.meuconcurso.identidade.application.dto;

import java.time.Instant;
import java.util.Set;

import br.com.meuconcurso.shared.domain.model.Perfil;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank @Size(max = 254) String username,
            @NotBlank @Size(max = 200) String password) {
    }

    public record RefreshRequest(@NotBlank @Size(max = 200) String refreshToken) {
    }

    public record SessaoResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresAt,
            long expiresIn,
            Instant refreshExpiresAt,
            UsuarioSessao user) {
    }

    public record UsuarioSessao(String id, String name, String username, String email, Set<Perfil> perfis) {
    }

    public record TrocarSenhaRequest(
            @NotBlank String senhaAtual,
            @NotBlank @Size(min = 8, max = 72) String novaSenha) {
    }

    public record EsqueciSenhaRequest(@NotBlank @Email @Size(max = 254) String email) {
    }

    public record ValidarTokenRequest(@NotBlank @Size(max = 200) String token) {
    }

    public record TokenValidoResponse(boolean valido, Instant expiraEm) {
    }

    public record RedefinirSenhaRequest(
            @NotBlank @Size(max = 200) String token,
            @NotBlank @Size(min = 8, max = 72) String novaSenha) {
    }
}
