package br.com.meuconcurso.simulados.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.meuconcurso.questoes.domain.model.Alternativa;
import br.com.meuconcurso.questoes.domain.model.Questao;
import br.com.meuconcurso.questoes.domain.model.TipoCorrecao;
import br.com.meuconcurso.questoes.domain.repository.AlternativaRepository;
import br.com.meuconcurso.shared.domain.exception.AcessoNegadoException;
import br.com.meuconcurso.shared.domain.exception.RecursoNaoEncontradoException;
import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;
import br.com.meuconcurso.shared.infrastructure.security.UsuarioAutenticado;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.RespostaRegistradaResponse;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.RespostaRequest;
import br.com.meuconcurso.simulados.domain.model.RespostaAlternativa;
import br.com.meuconcurso.simulados.domain.model.RespostaQuestao;
import br.com.meuconcurso.simulados.domain.model.Tentativa;
import br.com.meuconcurso.simulados.domain.repository.RespostaAlternativaRepository;
import br.com.meuconcurso.simulados.domain.repository.RespostaQuestaoRepository;
import br.com.meuconcurso.simulados.domain.repository.TentativaRepository;

@Service
public class RespostaQuestaoService {

    private final TentativaRepository tentativas;
    private final RespostaQuestaoRepository respostas;
    private final RespostaAlternativaRepository respostasAlternativas;
    private final AlternativaRepository alternativas;
    private final CorrecaoService correcao;
    private final UsuarioAutenticado usuario;
    private final Clock clock;

    public RespostaQuestaoService(TentativaRepository tentativas, RespostaQuestaoRepository respostas,
            RespostaAlternativaRepository respostasAlternativas, AlternativaRepository alternativas,
            CorrecaoService correcao, UsuarioAutenticado usuario, Clock clock) {
        this.tentativas = tentativas;
        this.respostas = respostas;
        this.respostasAlternativas = respostasAlternativas;
        this.alternativas = alternativas;
        this.correcao = correcao;
        this.usuario = usuario;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = TempoEsgotadoException.class)
    public RespostaRegistradaResponse registrar(Long idTentativa, RespostaRequest request) {
        Tentativa tentativa = tentativas.bloquear(idTentativa)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tentativa", idTentativa));
        if (!tentativa.getIdUsuario().equals(usuario.id())) {
            throw new AcessoNegadoException("A tentativa pertence a outro usuário.");
        }
        tentativa.exigirEmAndamento();
        Instant agora = clock.instant();
        if (tentativa.tempoEsgotadoEm(agora)) {
            correcao.finalizarBloqueada(tentativa, agora);
            throw new TempoEsgotadoException();
        }
        RespostaQuestao resposta = respostas.buscarNaTentativa(idTentativa, request.idQuestao())
                .orElseThrow(() -> new RegraNegocioException("A questão não faz parte desta tentativa."));
        Questao questao = resposta.getQuestao();
        Set<Long> idsSelecionados = request.alternativas() == null ? Set.of()
                : new LinkedHashSet<>(request.alternativas());
        if (request.alternativas() != null && idsSelecionados.size() != request.alternativas().size()) {
            throw new RegraNegocioException("A mesma alternativa foi informada mais de uma vez.");
        }
        String texto = request.respostaTexto() == null || request.respostaTexto().isBlank()
                ? null : request.respostaTexto().strip();

        List<Alternativa> escolhidas = validar(questao, idsSelecionados, texto);
        boolean respondida = questao.getTipoCorrecao() == TipoCorrecao.MANUAL ? texto != null : !escolhidas.isEmpty();

        respostasAlternativas.removerDaResposta(resposta.getId());
        respostasAlternativas.saveAll(escolhidas.stream().map(a -> new RespostaAlternativa(resposta, a)).toList());
        resposta.registrar(respondida, questao.getTipoCorrecao() == TipoCorrecao.MANUAL ? texto : null,
                request.tempoGastoSegundos(), agora);
        respostas.saveAndFlush(resposta);
        return new RespostaRegistradaResponse(resposta.getId(), questao.getId(), resposta.isRespondida(),
                escolhidas.stream().map(Alternativa::getId).sorted().toList(), resposta.getRespostaTexto(),
                resposta.getTempoGastoSegundos(), resposta.getDataResposta());
    }

    private List<Alternativa> validar(Questao questao, Set<Long> ids, String texto) {
        if (questao.getTipoCorrecao() == TipoCorrecao.MANUAL) {
            if (!ids.isEmpty()) {
                throw new RegraNegocioException("Questão discursiva deve ser respondida com texto.");
            }
            return List.of();
        }
        if (texto != null) {
            throw new RegraNegocioException("Questão objetiva deve ser respondida com alternativas.");
        }
        if (questao.getTipoCorrecao() == TipoCorrecao.UNICA && ids.size() > 1) {
            throw new RegraNegocioException("Esta questão aceita apenas uma alternativa.");
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, Alternativa> daQuestao = alternativas.findByQuestaoIdOrderByOrdemAsc(questao.getId()).stream()
                .collect(Collectors.toMap(Alternativa::getId, Function.identity()));
        if (!daQuestao.keySet().containsAll(ids)) {
            throw new RegraNegocioException("Alternativa informada não pertence à questão.");
        }
        return ids.stream().map(daQuestao::get).toList();
    }
}
