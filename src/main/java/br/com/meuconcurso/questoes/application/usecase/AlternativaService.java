package br.com.meuconcurso.questoes.application.usecase;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.AlternativaRequest;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.AlternativaResponse;
import br.com.meuconcurso.questoes.application.mapper.QuestaoMapper;
import br.com.meuconcurso.questoes.domain.model.Alternativa;
import br.com.meuconcurso.questoes.domain.model.Questao;
import br.com.meuconcurso.questoes.domain.model.TipoQuestao;
import br.com.meuconcurso.questoes.domain.repository.AlternativaRepository;
import br.com.meuconcurso.questoes.domain.repository.QuestaoRepository;
import br.com.meuconcurso.shared.domain.exception.RecursoNaoEncontradoException;
import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;
import br.com.meuconcurso.shared.infrastructure.security.UsuarioAutenticado;
import jakarta.persistence.EntityManager;

@Service
public class AlternativaService {

    private final AlternativaRepository alternativas;
    private final QuestaoRepository questoes;
    private final PoliticaVersionamentoQuestao politica;
    private final UsuarioAutenticado usuario;
    private final EntityManager entityManager;

    public AlternativaService(AlternativaRepository alternativas, QuestaoRepository questoes,
            PoliticaVersionamentoQuestao politica, UsuarioAutenticado usuario, EntityManager entityManager) {
        this.alternativas = alternativas;
        this.questoes = questoes;
        this.politica = politica;
        this.usuario = usuario;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<AlternativaResponse> listar(Long idQuestao) {
        carregarQuestao(idQuestao);
        return alternativas.findByQuestaoIdOrderByOrdemAsc(idQuestao).stream()
                .map(QuestaoMapper::paraResponse)
                .toList();
    }

    @Transactional
    public AlternativaResponse adicionar(Long idQuestao, AlternativaRequest request) {
        Questao questao = carregarEditavel(idQuestao);
        if (questao.getTipo() == TipoQuestao.DISCURSIVA) {
            throw new RegraNegocioException("Questão discursiva não possui alternativas.");
        }
        Alternativa alternativa = new Alternativa(questao);
        QuestaoMapper.copiar(request, alternativa, alternativas.maiorOrdem(idQuestao) + 1);
        alternativa.setIdUsuarioInclusao(usuario.id());
        alternativas.saveAndFlush(alternativa);
        politica.revalidarSePublicada(questao);
        return QuestaoMapper.paraResponse(alternativa);
    }

    @Transactional
    public AlternativaResponse atualizar(Long idQuestao, Long idAlternativa, AlternativaRequest request) {
        Questao questao = carregarEditavel(idQuestao);
        Alternativa alternativa = carregar(idQuestao, idAlternativa);
        QuestaoMapper.copiar(request, alternativa, alternativa.getOrdem());
        alternativa.setIdUsuarioAtualizacao(usuario.id());
        alternativas.saveAndFlush(alternativa);
        politica.revalidarSePublicada(questao);
        return QuestaoMapper.paraResponse(alternativa);
    }

    @Transactional
    public void remover(Long idQuestao, Long idAlternativa) {
        Questao questao = carregarEditavel(idQuestao);
        Alternativa alternativa = carregar(idQuestao, idAlternativa);
        if (alternativas.possuiRespostas(idAlternativa)) {
            throw new RegraNegocioException("A alternativa já foi escolhida em tentativas e não pode ser removida.");
        }
        alternativas.delete(alternativa);
        alternativas.flush();
        politica.revalidarSePublicada(questao);
    }

    @Transactional
    public List<AlternativaResponse> reordenar(Long idQuestao, List<Long> idsNaOrdem) {
        carregarEditavel(idQuestao);
        List<Alternativa> atuais = alternativas.findByQuestaoIdOrderByOrdemAsc(idQuestao);
        if (idsNaOrdem.size() != atuais.size() || new HashSet<>(idsNaOrdem).size() != idsNaOrdem.size()) {
            throw new RegraNegocioException("Informe todas as alternativas da questão, sem repetição.");
        }
        Map<Long, Alternativa> porId = atuais.stream().collect(Collectors.toMap(Alternativa::getId, Function.identity()));
        if (!porId.keySet().containsAll(idsNaOrdem)) {
            throw new RegraNegocioException("A lista contém alternativas que não pertencem à questão.");
        }
        int deslocamento = atuais.size() + 1000;
        for (Alternativa a : atuais) {
            a.setOrdem(a.getOrdem() + deslocamento);
        }
        alternativas.flush();
        for (int i = 0; i < idsNaOrdem.size(); i++) {
            Alternativa a = porId.get(idsNaOrdem.get(i));
            a.setOrdem(i + 1);
            a.setIdUsuarioAtualizacao(usuario.id());
        }
        alternativas.flush();
        entityManager.clear();
        return listar(idQuestao);
    }

    private Questao carregarEditavel(Long idQuestao) {
        Questao questao = carregarQuestao(idQuestao);
        usuario.exigirAutoria(questao.getIdUsuarioInclusao());
        politica.exigirEstruturaEditavel(questao);
        return questao;
    }

    private Questao carregarQuestao(Long idQuestao) {
        return questoes.findWithConcursoById(idQuestao)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Questão", idQuestao));
    }

    private Alternativa carregar(Long idQuestao, Long idAlternativa) {
        return alternativas.findByIdAndQuestaoId(idAlternativa, idQuestao)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Alternativa", idAlternativa));
    }
}
