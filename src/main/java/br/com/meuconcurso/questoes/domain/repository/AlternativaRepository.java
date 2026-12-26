package br.com.meuconcurso.questoes.domain.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import br.com.meuconcurso.questoes.domain.model.Alternativa;

public interface AlternativaRepository extends JpaRepository<Alternativa, Long> {

    List<Alternativa> findByQuestaoIdOrderByOrdemAsc(Long idQuestao);

    List<Alternativa> findByQuestaoIdInOrderByOrdemAsc(Collection<Long> idsQuestao);

    Optional<Alternativa> findByIdAndQuestaoId(Long id, Long idQuestao);

    @Query("select coalesce(max(a.ordem), 0) from Alternativa a where a.questao.id = :idQuestao")
    int maiorOrdem(Long idQuestao);

    @Query(value = "select exists (select 1 from tab_resposta_alternativa r where r.id_alternativa = :idAlternativa)",
            nativeQuery = true)
    boolean possuiRespostas(Long idAlternativa);
}
