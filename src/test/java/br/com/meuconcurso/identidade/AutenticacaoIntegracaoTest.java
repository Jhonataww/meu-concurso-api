package br.com.meuconcurso.identidade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import br.com.meuconcurso.support.IntegracaoBase;
import tools.jackson.databind.JsonNode;

class AutenticacaoIntegracaoTest extends IntegracaoBase {

    @Test
    void loginRetornaContratoEsperadoPeloFrontend() throws Exception {
        var criado = criarUsuario("ALUNO");
        JsonNode sessao = login(criado.login(), SENHA_PADRAO);

        assertThat(sessao.get("tokenType").asString()).isEqualTo("Bearer");
        assertThat(sessao.get("refreshToken").asString()).isNotBlank();
        assertThat(sessao.get("expiresAt").asLong()).isGreaterThan(Instant.now().toEpochMilli());
        assertThat(sessao.get("expiresIn").asLong()).isEqualTo(900);
        assertThat(sessao.get("user").get("id").asString()).isEqualTo(String.valueOf(criado.id()));
        assertThat(sessao.get("user").get("username").asString()).isEqualTo(criado.login());
        assertThat(sessao.get("user").get("name").asString()).isNotBlank();
    }

    @Test
    void accessTokenSegueOPadraoJwt() throws Exception {
        var criado = criarUsuario("PROFESSOR");
        String[] partes = criado.token().split("\\.");
        assertThat(partes).hasSize(3);
        JsonNode cabecalho = json.readTree(new String(Base64.getUrlDecoder().decode(partes[0]), StandardCharsets.UTF_8));
        JsonNode claims = json.readTree(new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8));

        assertThat(cabecalho.get("alg").asString()).isEqualTo("HS256");
        assertThat(cabecalho.get("typ").asString()).isEqualTo("JWT");
        assertThat(claims.get("iss").asString()).isEqualTo("meu-concurso-api");
        assertThat(claims.get("aud").toString()).contains("meu-concurso-ui");
        assertThat(claims.get("sub").asString()).isEqualTo(String.valueOf(criado.id()));
        assertThat(claims.get("jti").asString()).isNotBlank();
        assertThat(claims.get("exp").asLong()).isGreaterThan(claims.get("iat").asLong());
        assertThat(claims.has("nbf")).isTrue();
        assertThat(claims.get("roles").toString()).contains("PROFESSOR");
    }

    @Test
    void credenciaisInvalidasRetornam401SemRevelarUsuario() throws Exception {
        var criado = criarUsuario("ALUNO");
        var senhaErrada = post("/api/auth/login", null, Map.of("username", criado.login(), "password", "Errada123"));
        var inexistente = post("/api/auth/login", null, Map.of("username", "nao.existe", "password", "Errada123"));

        senhaErrada.esperar(401);
        inexistente.esperar(401);
        assertThat(senhaErrada.corpo().get("detail").asString())
                .isEqualTo(inexistente.corpo().get("detail").asString());
    }

    @Test
    void contaEBloqueadaAposExcessoDeTentativas() throws Exception {
        var criado = criarUsuario("ALUNO");
        for (int i = 0; i < 3; i++) {
            post("/api/auth/login", null, Map.of("username", criado.login(), "password", "Errada123")).esperar(401);
        }
        post("/api/auth/login", null, Map.of("username", criado.login(), "password", SENHA_PADRAO)).esperar(423);
    }

    @Test
    void refreshRotacionaTokenEDetectaReuso() throws Exception {
        var criado = criarUsuario("ALUNO");
        var renovado = post("/api/auth/refresh", null, Map.of("refreshToken", criado.refreshToken())).esperar(200);
        String novoRefresh = renovado.corpo().get("refreshToken").asString();
        assertThat(novoRefresh).isNotEqualTo(criado.refreshToken());

        post("/api/auth/refresh", null, Map.of("refreshToken", criado.refreshToken())).esperar(401);
        post("/api/auth/refresh", null, Map.of("refreshToken", novoRefresh)).esperar(401);
    }

    @Test
    void logoutRevogaRefreshToken() throws Exception {
        var criado = criarUsuario("ALUNO");
        post("/api/auth/logout", null, Map.of("refreshToken", criado.refreshToken())).esperar(204);
        post("/api/auth/refresh", null, Map.of("refreshToken", criado.refreshToken())).esperar(401);
    }

    @Test
    void trocarSenhaExigeSenhaAtualERevogaSessoes() throws Exception {
        var criado = criarUsuario("ALUNO");
        post("/api/auth/trocar-senha", criado.token(), Map.of("senhaAtual", "Errada123", "novaSenha", "NovaSenha123"))
                .esperar(422);
        post("/api/auth/trocar-senha", criado.token(), Map.of("senhaAtual", SENHA_PADRAO, "novaSenha", "fraca"))
                .esperar(400);
        post("/api/auth/trocar-senha", criado.token(), Map.of("senhaAtual", SENHA_PADRAO, "novaSenha", "NovaSenha123"))
                .esperar(204);

        post("/api/auth/refresh", null, Map.of("refreshToken", criado.refreshToken())).esperar(401);
        login(criado.login(), "NovaSenha123");
        post("/api/auth/login", null, Map.of("username", criado.login(), "password", SENHA_PADRAO)).esperar(401);
    }

    @Test
    void esqueciSenhaEnviaTokenQueRedefineASenhaUmaUnicaVez() throws Exception {
        var criado = criarUsuario("ALUNO");
        post("/api/auth/esqueci-senha", null, Map.of("email", criado.email().toUpperCase())).esperar(202);

        ArgumentCaptor<String> token = ArgumentCaptor.forClass(String.class);
        verify(notificador).enviar(argThat(u -> u.getId().equals(criado.id())), token.capture(), any(Instant.class));

        post("/api/auth/redefinir-senha/validar", null, Map.of("token", "token-invalido")).esperar(422);
        var valido = post("/api/auth/redefinir-senha/validar", null, Map.of("token", token.getValue())).esperar(200);
        assertThat(valido.corpo().get("valido").asBoolean()).isTrue();

        post("/api/auth/redefinir-senha", null, Map.of("token", token.getValue(), "novaSenha", "Redefinida123"))
                .esperar(204);
        login(criado.login(), "Redefinida123");
        post("/api/auth/refresh", null, Map.of("refreshToken", criado.refreshToken())).esperar(401);
        post("/api/auth/redefinir-senha", null, Map.of("token", token.getValue(), "novaSenha", "Outra12345"))
                .esperar(422);
    }

    @Test
    void esqueciSenhaNaoRevelaEmailInexistente() throws Exception {
        post("/api/auth/esqueci-senha", null, Map.of("email", "ninguem@meuconcurso.test")).esperar(202);
        verify(notificador, never()).enviar(argThat(u -> "ninguem@meuconcurso.test".equals(u.getEmail())),
                any(), any());
    }

    @Test
    void novoPedidoDeRedefinicaoInvalidaOAnterior() throws Exception {
        var criado = criarUsuario("ALUNO");
        ArgumentCaptor<String> token = ArgumentCaptor.forClass(String.class);
        post("/api/auth/esqueci-senha", null, Map.of("email", criado.email())).esperar(202);
        post("/api/auth/esqueci-senha", null, Map.of("email", criado.email())).esperar(202);
        verify(notificador, times(2))
                .enviar(argThat(u -> u.getId().equals(criado.id())), token.capture(), any(Instant.class));
        List<String> tokens = token.getAllValues();

        post("/api/auth/redefinir-senha/validar", null, Map.of("token", tokens.get(0))).esperar(422);
        post("/api/auth/redefinir-senha/validar", null, Map.of("token", tokens.get(1))).esperar(200);
    }

    @Test
    void rotasProtegidasExigemTokenEPerfil() throws Exception {
        var aluno = criarUsuario("ALUNO");
        get("/api/usuarios/me", null).esperar(401);
        get("/api/usuarios/me", "token.invalido.qualquer").esperar(401);
        get("/api/usuarios/me", aluno.token()).esperar(200);
        get("/api/usuarios", aluno.token()).esperar(403);
        post("/api/concursos", aluno.token(), Map.of("tipo", "OUTRO", "nome", "X", "anoProva", 2024)).esperar(403);
        get("/api/concursos", aluno.token()).esperar(200);
        get("/api/usuarios", tokenAdmin()).esperar(200);
        get("/api/rota-nao-mapeada", null).esperar(401);
        get("/api/rota-nao-mapeada", aluno.token()).esperar(403);
        get("/api/rota-nao-mapeada", tokenAdmin()).esperar(403);
    }

    @Test
    void usuarioDesativadoNaoConsegueEntrar() throws Exception {
        var aluno = criarUsuario("ALUNO");
        var desativado = chamar("PATCH", "/api/usuarios/" + aluno.id() + "/status", tokenAdmin(),
                Map.of("ativo", false)).esperar(200);
        assertThat(desativado.corpo().get("ativo").asBoolean()).isFalse();
        post("/api/auth/login", null, Map.of("username", aluno.login(), "password", SENHA_PADRAO)).esperar(401);
        post("/api/auth/refresh", null, Map.of("refreshToken", aluno.refreshToken())).esperar(401);
    }

    @Test
    void loginNormalizaUsuario() throws Exception {
        var criado = criarUsuario("ALUNO");
        JsonNode sessao = login("  " + criado.login().toUpperCase() + " ", SENHA_PADRAO);
        assertThat(sessao.get("user").get("username").asString()).isEqualTo(criado.login());
    }
}
