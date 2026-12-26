package br.com.meuconcurso.identidade.domain.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.com.meuconcurso.identidade.domain.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @EntityGraph(attributePaths = "perfis")
    Optional<Usuario> findByLogin(String login);

    @EntityGraph(attributePaths = "perfis")
    Optional<Usuario> findWithPerfisById(Long id);

    Optional<Usuario> findByEmailAndAtivoTrue(String email);

    boolean existsByLogin(String login);

    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = "perfis")
    Page<Usuario> findAllBy(Pageable pageable);
}
