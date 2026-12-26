package br.com.meuconcurso.simulados.domain.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import br.com.meuconcurso.simulados.domain.model.RespostaQuestao;

public interface RespostaQuestaoRepository extends JpaRepository<RespostaQuestao, Long> {

    @Query("""
            select r from RespostaQuestao r
            join fetch r.questao
            where r.tentativa.id = :idTentativa
            order by r.ordemApresentacao
            """)
    List<RespostaQuestao> listarDaTentativa(Long idTentativa);

    @Query("""
            select r from RespostaQuestao r
            join fetch r.questao
            where r.tentativa.id = :idTentativa and r.questao.id = :idQuestao
            """)
    Optional<RespostaQuestao> buscarNaTentativa(Long idTentativa, Long idQuestao);

    @Query("""
            select r from RespostaQuestao r
            join fetch r.questao
            where r.tentativa.id = :idTentativa and r.id = :idResposta
            """)
    Optional<RespostaQuestao> buscarPorId(Long idTentativa, Long idResposta);
}
