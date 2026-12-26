package br.com.meuconcurso.identidade.infrastructure.messaging;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import br.com.meuconcurso.identidade.application.port.NotificadorRedefinicaoSenha;
import br.com.meuconcurso.identidade.domain.model.Usuario;

@Component
public class EmailNotificadorRedefinicaoSenha implements NotificadorRedefinicaoSenha {

    private static final Logger LOG = LoggerFactory.getLogger(EmailNotificadorRedefinicaoSenha.class);

    private final JavaMailSender mailSender;
    private final String remetente;
    private final String urlFrontend;

    public EmailNotificadorRedefinicaoSenha(JavaMailSender mailSender,
            @Value("${app.mail.remetente}") String remetente,
            @Value("${app.frontend.url}") String urlFrontend) {
        this.mailSender = mailSender;
        this.remetente = remetente;
        this.urlFrontend = urlFrontend;
    }

    @Override
    public void enviar(Usuario usuario, String token, Instant expiraEm) {
        long minutos = Math.max(1, Duration.between(Instant.now(), expiraEm).toMinutes());
        String link = urlFrontend + "/redefinir-senha?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
        SimpleMailMessage mensagem = new SimpleMailMessage();
        mensagem.setFrom(remetente);
        mensagem.setTo(usuario.getEmail());
        mensagem.setSubject("MEU Concurso - Redefinição de senha");
        mensagem.setText("""
                Olá, %s.

                Recebemos um pedido para redefinir a sua senha.
                Acesse o link abaixo ou informe o código na plataforma:

                %s

                Código: %s

                O código vale por %d minutos e só pode ser usado uma vez.
                Se você não fez este pedido, ignore esta mensagem.
                """.formatted(usuario.getNome(), link, token, minutos));
        try {
            mailSender.send(mensagem);
        } catch (MailException ex) {
            LOG.error("Falha ao enviar e-mail de redefinição de senha para o usuário {}", usuario.getId(), ex);
        }
    }
}
