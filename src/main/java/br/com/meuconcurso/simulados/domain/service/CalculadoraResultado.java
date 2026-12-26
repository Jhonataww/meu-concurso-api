package br.com.meuconcurso.simulados.domain.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import br.com.meuconcurso.simulados.domain.model.RespostaQuestao;
import br.com.meuconcurso.simulados.domain.model.ResultadoTentativa;

public final class CalculadoraResultado {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private CalculadoraResultado() {
    }

    public static ResultadoTentativa calcular(List<RespostaQuestao> respostas, RegraPontuacao regra) {
        int acertos = 0;
        int erros = 0;
        int naoRespondidas = 0;
        int pendentes = 0;
        BigDecimal pontuacao = BigDecimal.ZERO;
        BigDecimal maxima = BigDecimal.ZERO;
        for (RespostaQuestao r : respostas) {
            maxima = maxima.add(r.getPontos());
            if (!r.isRespondida()) {
                naoRespondidas++;
            } else if (r.getCorreta() == null) {
                pendentes++;
            } else if (r.getCorreta()) {
                acertos++;
            } else {
                erros++;
            }
            pontuacao = pontuacao.add(regra.pontosObtidos(r));
        }
        BigDecimal percentual = maxima.signum() == 0
                ? BigDecimal.ZERO.setScale(2)
                : pontuacao.multiply(CEM).divide(maxima, 2, RoundingMode.HALF_UP);
        return new ResultadoTentativa(acertos, erros, naoRespondidas, pendentes,
                pontuacao.setScale(2, RoundingMode.HALF_UP), maxima.setScale(2, RoundingMode.HALF_UP), percentual);
    }
}
