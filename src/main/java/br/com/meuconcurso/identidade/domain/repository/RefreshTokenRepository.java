package br.com.meuconcurso.identidade.domain.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import br.com.meuconcurso.identidade.domain.model.RefreshToken;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from RefreshToken t join fetch t.usuario where t.tokenHash = :tokenHash")
    Optional<RefreshToken> bloquearPorHash(String tokenHash);

    @Modifying
    @Query("update RefreshToken t set t.revogacao = :agora where t.familia = :familia and t.revogacao is null")
    int revogarFamilia(UUID familia, Instant agora);

    @Modifying
    @Query("update RefreshToken t set t.revogacao = :agora where t.usuario.id = :idUsuario and t.revogacao is null")
    int revogarTodosDoUsuario(Long idUsuario, Instant agora);
}
