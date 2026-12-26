package br.com.meuconcurso.simulados.domain.service;

import java.util.Set;

import br.com.meuconcurso.questoes.domain.model.TipoCorrecao;

public final class CorretorAutomatico {

    private CorretorAutomatico() {
    }

    public static Boolean corrigir(TipoCorrecao tipo, Set<Long> selecionadas, Set<Long> corretas) {
        return switch (tipo) {
            case MANUAL -> null;
            case UNICA -> selecionadas.size() == 1 && corretas.size() == 1 && corretas.containsAll(selecionadas);
            case MULTIPLA -> !selecionadas.isEmpty() && selecionadas.equals(corretas);
        };
    }
}
