package br.com.meuconcurso.identidade.application;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import br.com.meuconcurso.identidade.domain.service.PoliticaSenha;
import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;

class PoliticaSenhaTest {

    @Test
    void aceitaSenhaComLetrasENumeros() {
        assertThatCode(() -> PoliticaSenha.validar("Senha123")).doesNotThrowAnyException();
    }

    @Test
    void rejeitaSenhasFracasOuInvalidas() {
        for (String senha : new String[] {null, "curta1", "somenteletras", "1234567890", " Senha123", "Senha123 ",
                "a1".repeat(40)}) {
            assertThatThrownBy(() -> PoliticaSenha.validar(senha)).as(String.valueOf(senha))
                    .isInstanceOf(RegraNegocioException.class);
        }
    }
}
