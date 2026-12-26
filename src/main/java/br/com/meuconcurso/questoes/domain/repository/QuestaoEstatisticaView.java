package br.com.meuconcurso.questoes.domain.repository;

import java.math.BigDecimal;

public interface QuestaoEstatisticaView {

    Long getIdQuestao();

    Long getQtRespostas();

    Long getQtAcertos();

    Long getQtErros();

    Long getQtNaoRespondidas();

    Long getQtAlunosAcertaram();

    Long getQtAlunosErraram();

    BigDecimal getPcAcerto();
}
