package br.com.meuconcurso.simulados.application.mapper;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import br.com.meuconcurso.questoes.domain.model.Alternativa;
import br.com.meuconcurso.questoes.domain.model.Questao;
import br.com.meuconcurso.questoes.domain.repository.AlternativaRepository;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.AlternativaTentativaResponse;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.QuestaoTentativaResponse;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.TentativaResponse;
import br.com.meuconcurso.simulados.domain.model.RespostaQuestao;
import br.com.meuconcurso.simulados.domain.model.Tentativa;
import br.com.meuconcurso.simulados.domain.repository.RespostaAlternativaRepository;
import br.com.meuconcurso.simulados.domain.repository.RespostaQuestaoRepository;

@Component
public class MontadorTentativa {

    private final RespostaQuestaoRepository respostas;
    private final RespostaAlternativaRepository respostasAlternativas;
    private final AlternativaRepository alternativas;

    public MontadorTentativa(RespostaQuestaoRepository respostas,
            RespostaAlternativaRepository respostasAlternativas, AlternativaRepository alternativas) {
        this.respostas = respostas;
        this.respostasAlternativas = respostasAlternativas;
        this.alternativas = alternativas;
    }

    public TentativaResponse montar(Tentativa tentativa, boolean gabaritoLiberado) {
        List<RespostaQuestao> lista = respostas.listarDaTentativa(tentativa.getId());
        List<Long> idsQuestao = lista.stream().map(r -> r.getQuestao().getId()).toList();
        List<Long> idsResposta = lista.stream().map(RespostaQuestao::getId).toList();
        Map<Long, List<Alternativa>> alternativasPorQuestao = idsQuestao.isEmpty() ? Map.of()
                : alternativas.findByQuestaoIdInOrderByOrdemAsc(idsQuestao).stream()
                        .collect(Collectors.groupingBy(a -> a.getQuestao().getId()));
        Map<Long, List<Long>> selecionadas = idsResposta.isEmpty() ? Map.of()
                : respostasAlternativas.listarDasRespostas(idsResposta).stream()
                        .collect(Collectors.groupingBy(ra -> ra.getResposta().getId(),
                                Collectors.mapping(ra -> ra.getAlternativa().getId(), Collectors.toList())));
        List<QuestaoTentativaResponse> questoes = lista.stream()
                .map(r -> questao(r, alternativasPorQuestao.getOrDefault(r.getQuestao().getId(), List.of()),
                        selecionadas.getOrDefault(r.getId(), List.of()), gabaritoLiberado))
                .toList();
        return new TentativaResponse(tentativa.getId(), tentativa.getSimulado().getId(),
                tentativa.getSimulado().getNome(), tentativa.getStatus(), tentativa.getInicio(), tentativa.limite(),
                tentativa.getFinalizacao(), tentativa.getAcertos(), tentativa.getErros(),
                tentativa.getNaoRespondidas(), tentativa.getPendentesCorrecao(), tentativa.getPontuacao(),
                tentativa.getPercentual(), tentativa.getTempoGastoSegundos(), gabaritoLiberado, questoes);
    }

    private static QuestaoTentativaResponse questao(RespostaQuestao r, List<Alternativa> alternativas,
            List<Long> selecionadas, boolean liberado) {
        Questao q = r.getQuestao();
        List<AlternativaTentativaResponse> opcoes = alternativas.stream()
                .map(a -> new AlternativaTentativaResponse(a.getId(), a.getCodigo(), a.getOrdem(), a.getTexto(),
                        liberado ? a.isCorreta() : null, liberado ? a.getJustificativa() : null))
                .toList();
        return new QuestaoTentativaResponse(r.getId(), r.getOrdemApresentacao(), r.getPontos(), q.getId(),
                q.getTipo(), q.getTipoCorrecao(), q.getEnunciado(), q.getTextoBase(), q.getDisciplina(),
                q.getAssunto(), opcoes, r.isRespondida(), selecionadas.stream().sorted().toList(),
                r.getRespostaTexto(), r.getDataResposta(),
                liberado ? r.getCorreta() : null,
                liberado ? r.getFeedbackCorrecao() : null,
                liberado ? q.getResolucao() : null);
    }
}
