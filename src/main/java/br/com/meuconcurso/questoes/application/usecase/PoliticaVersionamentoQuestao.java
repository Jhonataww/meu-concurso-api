package br.com.meuconcurso.questoes.application.usecase;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import br.com.meuconcurso.questoes.domain.model.OrigemQuestao;
import br.com.meuconcurso.questoes.domain.model.Questao;
import br.com.meuconcurso.questoes.domain.model.StatusQuestao;
import br.com.meuconcurso.questoes.domain.repository.AlternativaRepository;
import br.com.meuconcurso.questoes.domain.repository.QuestaoRepository;
import br.com.meuconcurso.questoes.domain.service.ValidadorQuestao;
import br.com.meuconcurso.shared.domain.exception.ConflitoException;

@Component
public class PoliticaVersionamentoQuestao {

    private final QuestaoRepository questoes;
    private final AlternativaRepository alternativas;
    private final boolean disciplinaObrigatoria;

    public PoliticaVersionamentoQuestao(QuestaoRepository questoes, AlternativaRepository alternativas,
            @Value("${app.questoes.disciplina-obrigatoria:true}") boolean disciplinaObrigatoria) {
        this.questoes = questoes;
        this.alternativas = alternativas;
        this.disciplinaObrigatoria = disciplinaObrigatoria;
    }

    public void exigirEstruturaEditavel(Questao questao) {
        if (questao.getStatus() == StatusQuestao.ANULADA) {
            throw new ConflitoException("Questão anulada não pode ter enunciado, alternativas ou gabarito alterados.");
        }
        if (questoes.possuiHistorico(questao.getId())) {
            String saida = questao.getOrigem() == OrigemQuestao.PROVA_OFICIAL
                    ? "Para corrigir o gabarito de prova oficial, anule a questão."
                    : "Crie uma nova versão da questão.";
            throw new ConflitoException(
                    "A questão já foi respondida em simulados e não pode ter enunciado, alternativas ou gabarito alterados. "
                            + saida);
        }
    }

    public void revalidarSePublicada(Questao questao) {
        if (questao.getStatus() == StatusQuestao.PUBLICADA) {
            validarParaPublicacao(questao);
        }
    }

    public void validarParaPublicacao(Questao questao) {
        ValidadorQuestao.validarParaPublicacao(questao,
                alternativas.findByQuestaoIdOrderByOrdemAsc(questao.getId()), disciplinaObrigatoria);
    }
}
