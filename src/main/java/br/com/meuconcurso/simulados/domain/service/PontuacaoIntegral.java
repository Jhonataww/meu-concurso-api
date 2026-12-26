package br.com.meuconcurso.simulados.domain.service;

import java.math.BigDecimal;

import br.com.meuconcurso.simulados.domain.model.RespostaQuestao;

public class PontuacaoIntegral implements RegraPontuacao {

    @Override
    public BigDecimal pontosObtidos(RespostaQuestao resposta) {
        return Boolean.TRUE.equals(resposta.getCorreta()) ? resposta.getPontos() : BigDecimal.ZERO;
    }
}
