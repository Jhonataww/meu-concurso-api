package br.com.meuconcurso.simulados.application.usecase;

import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;

public class TempoEsgotadoException extends RegraNegocioException {

    public TempoEsgotadoException() {
        super("O tempo limite do simulado terminou. A tentativa foi finalizada automaticamente.");
    }
}
