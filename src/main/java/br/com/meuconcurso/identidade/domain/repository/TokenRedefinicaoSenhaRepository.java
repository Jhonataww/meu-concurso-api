package br.com.meuconcurso.identidade.domain.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import br.com.meuconcurso.identidade.domain.model.TokenRedefinicaoSenha;

public interface TokenRedefinicaoSenhaRepository extends JpaRepository<TokenRedefinicaoSenha, Long> {

    @EntityGraph(attributePaths = "usuario")
    Optional<TokenRedefinicaoSenha> findByTokenHash(String tokenHash);

    @Modifying
    @Query("delete from TokenRedefinicaoSenha t where t.usuario.id = :idUsuario and t.utilizacao is null")
    int removerPendentesDoUsuario(Long idUsuario);
}
