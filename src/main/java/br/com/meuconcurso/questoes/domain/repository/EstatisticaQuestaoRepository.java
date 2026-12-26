package br.com.meuconcurso.questoes.domain.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import br.com.meuconcurso.questoes.domain.model.Questao;

public interface EstatisticaQuestaoRepository extends Repository<Questao, Long> {

    String COLUNAS = """
            v.id_questao as "idQuestao",
            v.qt_respostas as "qtRespostas",
            v.qt_acertos as "qtAcertos",
            v.qt_erros as "qtErros",
            v.qt_nao_respondidas as "qtNaoRespondidas",
            v.qt_alunos_acertaram as "qtAlunosAcertaram",
            v.qt_alunos_erraram as "qtAlunosErraram",
            v.pc_acerto as "pcAcerto"
            """;

    @Query(value = "select " + COLUNAS + " from vw_questao_estatistica v where v.id_questao = :idQuestao",
            nativeQuery = true)
    Optional<QuestaoEstatisticaView> buscarPorQuestao(Long idQuestao);

    @Query(value = "select " + COLUNAS + """
            from vw_questao_estatistica v
            join tab_questao q on q.id_questao = v.id_questao
            where (cast(:idConcurso as bigint) is null or q.id_concurso = :idConcurso)
            order by v.qt_respostas desc, v.id_questao
            """,
            countQuery = """
            select count(*) from tab_questao q
            where (cast(:idConcurso as bigint) is null or q.id_concurso = :idConcurso)
            """,
            nativeQuery = true)
    Page<QuestaoEstatisticaView> listar(Long idConcurso, Pageable pageable);
}
