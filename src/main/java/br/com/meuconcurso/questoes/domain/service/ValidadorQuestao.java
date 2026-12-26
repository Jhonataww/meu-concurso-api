package br.com.meuconcurso.questoes.domain.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import br.com.meuconcurso.questoes.domain.model.Alternativa;
import br.com.meuconcurso.questoes.domain.model.OrigemQuestao;
import br.com.meuconcurso.questoes.domain.model.Questao;
import br.com.meuconcurso.questoes.domain.model.StatusConcurso;
import br.com.meuconcurso.questoes.domain.model.TipoCorrecao;
import br.com.meuconcurso.questoes.domain.model.TipoQuestao;
import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;

public final class ValidadorQuestao {

    private ValidadorQuestao() {
    }

    public static void validarTipoCorrecao(TipoQuestao tipo, TipoCorrecao correcao) {
        String erro = erroTipoCorrecao(tipo, correcao);
        if (erro != null) {
            throw new RegraNegocioException(erro);
        }
    }

    public static void validarParaPublicacao(Questao questao, List<Alternativa> alternativas,
            boolean disciplinaObrigatoria) {
        List<String> erros = new ArrayList<>();
        if (questao.getEnunciado() == null || questao.getEnunciado().isBlank()) {
            erros.add("O enunciado é obrigatório.");
        }
        if (questao.getTipo() == null) {
            erros.add("O tipo da questão é obrigatório.");
        }
        if (questao.getTipoCorrecao() == null) {
            erros.add("O tipo de correção é obrigatório.");
        }
        if (questao.getOrigem() == null) {
            erros.add("A origem da questão é obrigatória.");
        }
        if (disciplinaObrigatoria && (questao.getDisciplina() == null || questao.getDisciplina().isBlank())) {
            erros.add("A disciplina é obrigatória.");
        }
        if (questao.getOrigem() == OrigemQuestao.PROVA_OFICIAL) {
            if (questao.getConcurso() == null) {
                erros.add("Questão de prova oficial deve estar vinculada a um concurso.");
            } else if (questao.getConcurso().getStatus() == StatusConcurso.ARQUIVADO) {
                erros.add("O concurso da questão está arquivado.");
            }
            if (questao.getNumero() == null) {
                erros.add("Questão de prova oficial deve ter número.");
            }
        }
        if (questao.getTipo() != null && questao.getTipoCorrecao() != null) {
            String erroTipo = erroTipoCorrecao(questao.getTipo(), questao.getTipoCorrecao());
            if (erroTipo != null) {
                erros.add(erroTipo);
            } else {
                erros.addAll(errosAlternativas(questao, alternativas));
            }
        }
        if (!erros.isEmpty()) {
            throw new RegraNegocioException("Questão inconsistente: " + String.join(" ", erros));
        }
    }

    private static List<String> errosAlternativas(Questao questao, List<Alternativa> alternativas) {
        List<String> erros = new ArrayList<>();
        if (questao.getTipo() == TipoQuestao.DISCURSIVA) {
            if (!alternativas.isEmpty()) {
                erros.add("Questão discursiva não deve possuir alternativas.");
            }
            return erros;
        }
        long corretas = alternativas.stream().filter(Alternativa::isCorreta).count();
        if (questao.getTipo() == TipoQuestao.CERTO_ERRADO && alternativas.size() != 2) {
            erros.add("Questão de certo ou errado deve possuir exatamente 2 alternativas.");
        }
        if (questao.getTipo() == TipoQuestao.OBJETIVA && alternativas.size() < 2) {
            erros.add("Questão objetiva deve possuir ao menos 2 alternativas.");
        }
        if (questao.getTipoCorrecao() == TipoCorrecao.UNICA && corretas != 1) {
            erros.add("Questão de resposta única deve possuir exatamente 1 alternativa correta (encontradas: "
                    + corretas + ").");
        }
        if (questao.getTipoCorrecao() == TipoCorrecao.MULTIPLA && corretas < 1) {
            erros.add("Questão de múltipla seleção deve possuir ao menos 1 alternativa correta.");
        }
        Set<String> codigos = new HashSet<>();
        for (Alternativa alternativa : alternativas) {
            if (alternativa.getTexto() == null || alternativa.getTexto().isBlank()) {
                erros.add("A alternativa " + alternativa.getCodigo() + " está sem texto.");
            }
            if (!codigos.add(alternativa.getCodigo().toUpperCase(Locale.ROOT))) {
                erros.add("Código de alternativa repetido: " + alternativa.getCodigo() + ".");
            }
        }
        return erros;
    }

    private static String erroTipoCorrecao(TipoQuestao tipo, TipoCorrecao correcao) {
        return switch (tipo) {
            case DISCURSIVA -> correcao == TipoCorrecao.MANUAL ? null
                    : "Questão discursiva deve utilizar correção manual.";
            case CERTO_ERRADO -> correcao == TipoCorrecao.UNICA ? null
                    : "Questão de certo ou errado deve utilizar correção única.";
            case OBJETIVA -> correcao != TipoCorrecao.MANUAL ? null
                    : "Questão objetiva deve utilizar correção única ou múltipla.";
        };
    }
}
