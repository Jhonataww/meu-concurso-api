package br.com.meuconcurso.identidade.domain.service;

import java.nio.charset.StandardCharsets;

import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;

public final class PoliticaSenha {

    public static final int TAMANHO_MINIMO = 8;
    private static final int LIMITE_BYTES_BCRYPT = 72;

    private PoliticaSenha() {
    }

    public static void validar(String senha) {
        if (senha == null || senha.length() < TAMANHO_MINIMO) {
            throw new RegraNegocioException("A senha deve ter no mínimo " + TAMANHO_MINIMO + " caracteres.");
        }
        if (senha.getBytes(StandardCharsets.UTF_8).length > LIMITE_BYTES_BCRYPT) {
            throw new RegraNegocioException("A senha deve ter no máximo " + LIMITE_BYTES_BCRYPT + " bytes.");
        }
        if (senha.chars().noneMatch(Character::isLetter) || senha.chars().noneMatch(Character::isDigit)) {
            throw new RegraNegocioException("A senha deve conter letras e números.");
        }
        if (!senha.strip().equals(senha)) {
            throw new RegraNegocioException("A senha não pode começar nem terminar com espaços.");
        }
    }
}
