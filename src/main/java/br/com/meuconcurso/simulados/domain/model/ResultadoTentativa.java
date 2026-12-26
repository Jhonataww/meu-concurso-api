package br.com.meuconcurso.simulados.domain.model;

import java.math.BigDecimal;

public record ResultadoTentativa(
        int acertos,
        int erros,
        int naoRespondidas,
        int pendentes,
        BigDecimal pontuacao,
        BigDecimal pontuacaoMaxima,
        BigDecimal percentual) {
}
