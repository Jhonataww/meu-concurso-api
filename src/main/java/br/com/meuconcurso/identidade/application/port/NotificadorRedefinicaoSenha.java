package br.com.meuconcurso.identidade.application.port;

import java.time.Instant;

import br.com.meuconcurso.identidade.domain.model.Usuario;

public interface NotificadorRedefinicaoSenha {

    void enviar(Usuario usuario, String token, Instant expiraEm);
}
