package br.com.meuconcurso.questoes.application.usecase;

import java.time.Clock;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoResponse;
import br.com.meuconcurso.questoes.application.mapper.QuestaoMapper;
import br.com.meuconcurso.questoes.domain.model.Alternativa;
import br.com.meuconcurso.questoes.domain.model.Questao;
import br.com.meuconcurso.questoes.domain.repository.AlternativaRepository;
import br.com.meuconcurso.questoes.domain.repository.QuestaoRepository;
import br.com.meuconcurso.questoes.infrastructure.client.OllamaClient;
import br.com.meuconcurso.questoes.infrastructure.client.OllamaClient.GerarRequest;
import br.com.meuconcurso.questoes.infrastructure.client.OllamaClient.GerarResponse;
import br.com.meuconcurso.questoes.infrastructure.client.OllamaClient.Opcoes;
import br.com.meuconcurso.shared.domain.exception.RecursoNaoEncontradoException;
import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;
import br.com.meuconcurso.shared.infrastructure.security.UsuarioAutenticado;

@Service
public class AnaliseIaQuestaoService {

    private static final Logger LOG = LoggerFactory.getLogger(AnaliseIaQuestaoService.class);

    private final QuestaoRepository questoes;
    private final AlternativaRepository alternativas;
    private final OllamaClient ollama;
    private final TransactionTemplate transacao;
    private final Clock clock;
    private final UsuarioAutenticado usuario;
    private final String modeloPadrao;
    private final boolean pensar;
    private final int maximoTokens;

    public AnaliseIaQuestaoService(QuestaoRepository questoes, AlternativaRepository alternativas,
            OllamaClient ollama, TransactionTemplate transacao, Clock clock, UsuarioAutenticado usuario,
            @Value("${app.clients.ollama.modelo}") String modeloPadrao,
            @Value("${app.clients.ollama.think:false}") boolean pensar,
            @Value("${app.clients.ollama.max-tokens:1024}") int maximoTokens) {
        this.questoes = questoes;
        this.alternativas = alternativas;
        this.ollama = ollama;
        this.transacao = transacao;
        this.clock = clock;
        this.usuario = usuario;
        this.modeloPadrao = modeloPadrao;
        this.pensar = pensar;
        this.maximoTokens = maximoTokens;
    }

    public QuestaoResponse analisar(Long idQuestao, String modeloSolicitado) {
        String modelo = modeloSolicitado == null || modeloSolicitado.isBlank() ? modeloPadrao : modeloSolicitado.trim();
        String prompt = transacao.execute(status -> {
            Questao questao = carregar(idQuestao);
            usuario.exigirAutoria(questao.getIdUsuarioInclusao());
            questao.iniciarAnaliseIa(modelo);
            return montarPrompt(questao, alternativas.findByQuestaoIdOrderByOrdemAsc(idQuestao));
        });
        String analise;
        try {
            GerarResponse resposta = ollama.gerar(new GerarRequest(modelo, prompt, false, pensar, new Opcoes(maximoTokens)));
            analise = resposta == null ? null : resposta.response();
        } catch (RuntimeException ex) {
            LOG.error("Falha ao solicitar análise da questão {} ao Ollama", idQuestao, ex);
            analise = null;
        }
        String resultado = analise == null || analise.isBlank() ? null : analise.strip();
        QuestaoResponse resposta = transacao.execute(status -> {
            Questao questao = carregar(idQuestao);
            if (resultado == null) {
                questao.falharAnaliseIa(clock.instant());
            } else {
                questao.concluirAnaliseIa(resultado, clock.instant());
            }
            questoes.saveAndFlush(questao);
            return QuestaoMapper.paraResponse(questao, alternativas.findByQuestaoIdOrderByOrdemAsc(idQuestao));
        });
        if (resultado == null) {
            throw new RegraNegocioException("O serviço de IA não retornou uma análise. Tente novamente mais tarde.");
        }
        return resposta;
    }

    private Questao carregar(Long idQuestao) {
        return questoes.findWithConcursoById(idQuestao)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Questão", idQuestao));
    }

    static String montarPrompt(Questao questao, List<Alternativa> alternativas) {
        StringBuilder sb = new StringBuilder();
        sb.append("Você é um professor especialista em concursos públicos e vestibulares. ")
                .append("Analise a questão abaixo em português do Brasil: explique o conteúdo cobrado, ")
                .append("justifique o gabarito e comente cada alternativa de forma objetiva.\n\n");
        if (questao.getDisciplina() != null) {
            sb.append("Disciplina: ").append(questao.getDisciplina()).append('\n');
        }
        if (questao.getAssunto() != null) {
            sb.append("Assunto: ").append(questao.getAssunto()).append('\n');
        }
        if (questao.getTextoBase() != null && !questao.getTextoBase().isBlank()) {
            sb.append("\nTexto base:\n").append(questao.getTextoBase()).append('\n');
        }
        sb.append("\nEnunciado:\n").append(questao.getEnunciado()).append('\n');
        if (!alternativas.isEmpty()) {
            sb.append("\nAlternativas:\n");
            alternativas.forEach(a -> sb.append(a.getCodigo()).append(") ").append(a.getTexto()).append('\n'));
            String gabarito = alternativas.stream().filter(Alternativa::isCorreta).map(Alternativa::getCodigo)
                    .collect(Collectors.joining(", "));
            sb.append("\nGabarito oficial: ").append(gabarito.isEmpty() ? "não informado" : gabarito).append('\n');
        } else {
            sb.append("\nQuestão discursiva: apresente os pontos esperados em uma resposta completa.\n");
        }
        return sb.toString();
    }
}
