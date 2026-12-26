package br.com.meuconcurso.simulados.domain.service;

import java.math.BigDecimal;

import br.com.meuconcurso.simulados.domain.model.RespostaQuestao;

public interface RegraPontuacao {

    BigDecimal pontosObtidos(RespostaQuestao resposta);
}
