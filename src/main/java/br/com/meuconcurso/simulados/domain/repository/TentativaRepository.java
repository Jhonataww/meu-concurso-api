package br.com.meuconcurso.simulados.domain.repository;

import java.util.Collection;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import br.com.meuconcurso.simulados.domain.model.StatusTentativa;
import br.com.meuconcurso.simulados.domain.model.Tentativa;
import jakarta.persistence.LockModeType;

public interface TentativaRepository extends JpaRepository<Tentativa, Long> {

    @EntityGraph(attributePaths = "simulado")
    Optional<Tentativa> findWithSimuladoById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Tentativa t join fetch t.simulado where t.id = :id")
    Optional<Tentativa> bloquear(Long id);

    @Query(value = "select id_usuario from tab_usuario where id_usuario = :idUsuario for update", nativeQuery = true)
    Optional<Long> bloquearUsuario(Long idUsuario);

    @EntityGraph(attributePaths = "simulado")
    Optional<Tentativa> findFirstBySimuladoIdAndIdUsuarioAndStatusOrderByInicioDesc(Long idSimulado, Long idUsuario,
            StatusTentativa status);

    long countBySimuladoIdAndIdUsuarioAndStatusIn(Long idSimulado, Long idUsuario, Collection<StatusTentativa> status);

    boolean existsBySimuladoId(Long idSimulado);

    @EntityGraph(attributePaths = "simulado")
    Page<Tentativa> findByIdUsuario(Long idUsuario, Pageable pageable);

    @EntityGraph(attributePaths = "simulado")
    Page<Tentativa> findByIdUsuarioAndSimuladoId(Long idUsuario, Long idSimulado, Pageable pageable);

    @EntityGraph(attributePaths = "simulado")
    Page<Tentativa> findByStatus(StatusTentativa status, Pageable pageable);
}
