package br.com.meuconcurso.questoes.domain.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import br.com.meuconcurso.questoes.domain.model.Questao;
import br.com.meuconcurso.questoes.domain.model.StatusQuestao;

public interface QuestaoRepository extends JpaRepository<Questao, Long>, JpaSpecificationExecutor<Questao> {

    @EntityGraph(attributePaths = "concurso")
    Optional<Questao> findWithConcursoById(Long id);

    Page<Questao> findByConcursoId(Long idConcurso, Pageable pageable);

    Page<Questao> findByConcursoIdAndStatus(Long idConcurso, StatusQuestao status, Pageable pageable);

    boolean existsByConcursoId(Long idConcurso);

    @Query(value = "select exists (select 1 from tab_resposta_questao r where r.id_questao = :idQuestao)",
            nativeQuery = true)
    boolean possuiHistorico(Long idQuestao);

    @Query(value = "select exists (select 1 from tab_simulado_questao s where s.id_questao = :idQuestao)",
            nativeQuery = true)
    boolean vinculadaASimulado(Long idQuestao);
}
