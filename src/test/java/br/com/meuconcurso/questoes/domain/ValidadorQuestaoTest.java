package br.com.meuconcurso.questoes.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.meuconcurso.questoes.domain.model.Alternativa;
import br.com.meuconcurso.questoes.domain.model.OrigemQuestao;
import br.com.meuconcurso.questoes.domain.model.Questao;
import br.com.meuconcurso.questoes.domain.model.TipoCorrecao;
import br.com.meuconcurso.questoes.domain.model.TipoQuestao;
import br.com.meuconcurso.questoes.domain.service.ValidadorQuestao;
import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;

class ValidadorQuestaoTest {

    private static Questao questao(TipoQuestao tipo, TipoCorrecao correcao) {
        Questao q = new Questao();
        q.setOrigem(OrigemQuestao.AUTORAL);
        q.setTipo(tipo);
        q.setTipoCorrecao(correcao);
        q.setEnunciado("Quanto é 2 + 2?");
        q.setDisciplina("Matemática");
        return q;
    }

    private static Alternativa alternativa(Questao q, String codigo, boolean correta) {
        Alternativa a = new Alternativa(q);
        a.setCodigo(codigo);
        a.setTexto("Texto " + codigo);
        a.setCorreta(correta);
        return a;
    }

    @Test
    void unicaExigeExatamenteUmaCorreta() {
        Questao q = questao(TipoQuestao.OBJETIVA, TipoCorrecao.UNICA);
        assertThatCode(() -> ValidadorQuestao.validarParaPublicacao(q,
                List.of(alternativa(q, "A", true), alternativa(q, "B", false)), true)).doesNotThrowAnyException();
        assertThatThrownBy(() -> ValidadorQuestao.validarParaPublicacao(q,
                List.of(alternativa(q, "A", true), alternativa(q, "B", true)), true))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("exatamente 1");
    }

    @Test
    void multiplaExigeAoMenosUmaCorreta() {
        Questao q = questao(TipoQuestao.OBJETIVA, TipoCorrecao.MULTIPLA);
        assertThatCode(() -> ValidadorQuestao.validarParaPublicacao(q,
                List.of(alternativa(q, "A", true), alternativa(q, "B", true)), true)).doesNotThrowAnyException();
        assertThatThrownBy(() -> ValidadorQuestao.validarParaPublicacao(q,
                List.of(alternativa(q, "A", false), alternativa(q, "B", false)), true))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void certoErradoExigeDuasAlternativas() {
        Questao q = questao(TipoQuestao.CERTO_ERRADO, TipoCorrecao.UNICA);
        assertThatThrownBy(() -> ValidadorQuestao.validarParaPublicacao(q,
                List.of(alternativa(q, "C", true), alternativa(q, "E", false), alternativa(q, "X", false)), true))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("exatamente 2");
    }

    @Test
    void discursivaUsaCorrecaoManualESemAlternativas() {
        Questao q = questao(TipoQuestao.DISCURSIVA, TipoCorrecao.MANUAL);
        assertThatCode(() -> ValidadorQuestao.validarParaPublicacao(q, List.of(), true)).doesNotThrowAnyException();
        assertThatThrownBy(() -> ValidadorQuestao.validarTipoCorrecao(TipoQuestao.DISCURSIVA, TipoCorrecao.UNICA))
                .isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> ValidadorQuestao.validarTipoCorrecao(TipoQuestao.OBJETIVA, TipoCorrecao.MANUAL))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void provaOficialExigeConcursoENumeroEDisciplinaQuandoObrigatoria() {
        Questao q = questao(TipoQuestao.OBJETIVA, TipoCorrecao.UNICA);
        q.setOrigem(OrigemQuestao.PROVA_OFICIAL);
        q.setDisciplina(null);
        assertThatThrownBy(() -> ValidadorQuestao.validarParaPublicacao(q,
                List.of(alternativa(q, "A", true), alternativa(q, "B", false)), true))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("concurso")
                .hasMessageContaining("número")
                .hasMessageContaining("disciplina");
    }

    @Test
    void enunciadoVazioECodigosRepetidosSaoRejeitados() {
        Questao q = questao(TipoQuestao.OBJETIVA, TipoCorrecao.UNICA);
        q.setEnunciado(" ");
        assertThatThrownBy(() -> ValidadorQuestao.validarParaPublicacao(q,
                List.of(alternativa(q, "A", true), alternativa(q, "a", false)), false))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("enunciado")
                .hasMessageContaining("repetido");
    }
}
