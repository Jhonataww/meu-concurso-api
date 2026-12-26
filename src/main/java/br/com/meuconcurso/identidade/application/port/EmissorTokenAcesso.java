package br.com.meuconcurso.identidade.application.port;

import java.time.Instant;

import br.com.meuconcurso.identidade.domain.model.Usuario;

public interface EmissorTokenAcesso {

    TokenAcesso emitir(Usuario usuario, Instant agora);

    record TokenAcesso(String valor, Instant expiraEm) {
    }
}
