package br.com.meuconcurso.identidade.infrastructure.config;

import java.util.EnumSet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.meuconcurso.identidade.domain.model.Usuario;
import br.com.meuconcurso.identidade.domain.repository.UsuarioRepository;
import br.com.meuconcurso.identidade.domain.service.PoliticaSenha;
import br.com.meuconcurso.shared.domain.model.Perfil;

@Component
public class AdminInicialRunner implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(AdminInicialRunner.class);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final String login;
    private final String nome;
    private final String email;
    private final String senha;

    public AdminInicialRunner(UsuarioRepository usuarios, PasswordEncoder passwordEncoder,
            @Value("${app.admin-inicial.login:}") String login,
            @Value("${app.admin-inicial.nome:Administrador}") String nome,
            @Value("${app.admin-inicial.email:}") String email,
            @Value("${app.admin-inicial.senha:}") String senha) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.login = login;
        this.nome = nome;
        this.email = email;
        this.senha = senha;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (login.isBlank() || senha.isBlank() || email.isBlank()) {
            return;
        }
        if (usuarios.existsByLogin(Usuario.normalizar(login))) {
            return;
        }
        PoliticaSenha.validar(senha);
        usuarios.save(new Usuario(nome, login, email, passwordEncoder.encode(senha), EnumSet.of(Perfil.ADMIN)));
        LOG.info("Usuário administrador inicial '{}' criado.", Usuario.normalizar(login));
    }
}
