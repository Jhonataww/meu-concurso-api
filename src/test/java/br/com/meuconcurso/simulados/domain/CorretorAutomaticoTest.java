package br.com.meuconcurso.simulados.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.Test;

import br.com.meuconcurso.questoes.domain.model.TipoCorrecao;
import br.com.meuconcurso.simulados.domain.service.CorretorAutomatico;

class CorretorAutomaticoTest {

    @Test
    void respostaUnicaComparaAlternativaSelecionada() {
        assertThat(CorretorAutomatico.corrigir(TipoCorrecao.UNICA, Set.of(1L), Set.of(1L))).isTrue();
        assertThat(CorretorAutomatico.corrigir(TipoCorrecao.UNICA, Set.of(2L), Set.of(1L))).isFalse();
        assertThat(CorretorAutomatico.corrigir(TipoCorrecao.UNICA, Set.of(1L, 2L), Set.of(1L))).isFalse();
    }

    @Test
    void respostaMultiplaExigeAcertoIntegral() {
        assertThat(CorretorAutomatico.corrigir(TipoCorrecao.MULTIPLA, Set.of(1L, 2L), Set.of(2L, 1L))).isTrue();
        assertThat(CorretorAutomatico.corrigir(TipoCorrecao.MULTIPLA, Set.of(1L), Set.of(1L, 2L))).isFalse();
        assertThat(CorretorAutomatico.corrigir(TipoCorrecao.MULTIPLA, Set.of(1L, 2L, 3L), Set.of(1L, 2L))).isFalse();
        assertThat(CorretorAutomatico.corrigir(TipoCorrecao.MULTIPLA, Set.of(), Set.of(1L))).isFalse();
    }

    @Test
    void correcaoManualNaoEAutomatica() {
        assertThat(CorretorAutomatico.corrigir(TipoCorrecao.MANUAL, Set.of(), Set.of())).isNull();
    }
}
