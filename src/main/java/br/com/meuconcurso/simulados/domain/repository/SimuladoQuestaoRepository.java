package br.com.meuconcurso.simulados.domain.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import br.com.meuconcurso.questoes.domain.model.StatusQuestao;
import br.com.meuconcurso.simulados.domain.model.SimuladoQuestao;

public interface SimuladoQuestaoRepository extends JpaRepository<SimuladoQuestao, Long> {

    @Query("""
            select sq from SimuladoQuestao sq
            join fetch sq.questao q
            where sq.simulado.id = :idSimulado
            order by sq.ordem
            """)
    List<SimuladoQuestao> listarComQuestao(Long idSimulado);

    @Query("""
            select sq from SimuladoQuestao sq
            join fetch sq.questao q
            where sq.simulado.id = :idSimulado and q.status = :status
            order by sq.ordem
            """)
    List<SimuladoQuestao> listarPorStatusDaQuestao(Long idSimulado, StatusQuestao status);

    Optional<SimuladoQuestao> findBySimuladoIdAndQuestaoId(Long idSimulado, Long idQuestao);

    boolean existsBySimuladoIdAndQuestaoId(Long idSimulado, Long idQuestao);

    @Query("select coalesce(max(sq.ordem), 0) from SimuladoQuestao sq where sq.simulado.id = :idSimulado")
    int maiorOrdem(Long idSimulado);

    void deleteBySimuladoId(Long idSimulado);
}
