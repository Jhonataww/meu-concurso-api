package br.com.meuconcurso.shared.domain.exception;

public class ContaBloqueadaException extends RuntimeException {

    public ContaBloqueadaException(String mensagem) {
        super(mensagem);
    }
}
