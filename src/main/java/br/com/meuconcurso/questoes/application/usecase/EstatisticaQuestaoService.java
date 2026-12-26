package br.com.meuconcurso.questoes.application.usecase;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.EstatisticaQuestaoResponse;
import br.com.meuconcurso.questoes.application.mapper.QuestaoMapper;
import br.com.meuconcurso.questoes.domain.repository.EstatisticaQuestaoRepository;
import br.com.meuconcurso.shared.application.dto.PaginaResponse;
import br.com.meuconcurso.shared.domain.exception.RecursoNaoEncontradoException;

@Service
public class EstatisticaQuestaoService {

    private final EstatisticaQuestaoRepository estatisticas;

    public EstatisticaQuestaoService(EstatisticaQuestaoRepository estatisticas) {
        this.estatisticas = estatisticas;
    }

    @Transactional(readOnly = true)
    public EstatisticaQuestaoResponse buscar(Long idQuestao) {
        return estatisticas.buscarPorQuestao(idQuestao)
                .map(QuestaoMapper::paraResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Questão", idQuestao));
    }

    @Transactional(readOnly = true)
    public PaginaResponse<EstatisticaQuestaoResponse> listar(Long idConcurso, Pageable pageable) {
        return PaginaResponse.de(estatisticas.listar(idConcurso, pageable), QuestaoMapper::paraResponse);
    }
}
