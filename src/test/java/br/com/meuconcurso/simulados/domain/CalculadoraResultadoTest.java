package br.com.meuconcurso.simulados.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.meuconcurso.simulados.domain.model.RespostaQuestao;
import br.com.meuconcurso.simulados.domain.model.ResultadoTentativa;
import br.com.meuconcurso.simulados.domain.service.CalculadoraResultado;
import br.com.meuconcurso.simulados.domain.service.PontuacaoIntegral;

class CalculadoraResultadoTest {

    private static RespostaQuestao resposta(boolean respondida, Boolean correta, String pontos) {
        RespostaQuestao r = mock(RespostaQuestao.class);
        when(r.isRespondida()).thenReturn(respondida);
        when(r.getCorreta()).thenReturn(correta);
        when(r.getPontos()).thenReturn(new BigDecimal(pontos));
        return r;
    }

    @Test
    void separaAcertosErrosBrancosEPendentesECalculaPercentualPelaPontuacao() {
        List<RespostaQuestao> respostas = List.of(
                resposta(true, true, "2.00"),
                resposta(true, false, "1.00"),
                resposta(false, null, "1.00"),
                resposta(true, null, "4.00"));

        ResultadoTentativa r = CalculadoraResultado.calcular(respostas, new PontuacaoIntegral());

        assertThat(r.acertos()).isEqualTo(1);
        assertThat(r.erros()).isEqualTo(1);
        assertThat(r.naoRespondidas()).isEqualTo(1);
        assertThat(r.pendentes()).isEqualTo(1);
        assertThat(r.pontuacao()).isEqualByComparingTo("2.00");
        assertThat(r.pontuacaoMaxima()).isEqualByComparingTo("8.00");
        assertThat(r.percentual()).isEqualByComparingTo("25.00");
    }

    @Test
    void arredondaPercentualEmDuasCasas() {
        List<RespostaQuestao> respostas = List.of(resposta(true, true, "1"), resposta(true, false, "1"),
                resposta(true, false, "1"));
        assertThat(CalculadoraResultado.calcular(respostas, new PontuacaoIntegral()).percentual())
                .isEqualByComparingTo("33.33");
    }

    @Test
    void simuladoSemPontosTemPercentualZero() {
        ResultadoTentativa r = CalculadoraResultado.calcular(List.of(resposta(true, true, "0")),
                new PontuacaoIntegral());
        assertThat(r.percentual()).isEqualByComparingTo("0");
        assertThat(r.acertos()).isEqualTo(1);
    }
}
