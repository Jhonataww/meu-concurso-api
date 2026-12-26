package br.com.meuconcurso.support;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import br.com.meuconcurso.identidade.application.port.NotificadorRedefinicaoSenha;
import br.com.meuconcurso.questoes.infrastructure.client.OllamaClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
public abstract class IntegracaoBase {

    protected static final String ADMIN_LOGIN = "admin.teste";
    protected static final String ADMIN_SENHA = "SenhaAdmin123";
    protected static final String SENHA_PADRAO = "Senha12345";

    private static final AtomicLong SEQUENCIA = new AtomicLong(System.nanoTime() % 1_000_000);

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JsonMapper json;

    @MockitoBean
    protected NotificadorRedefinicaoSenha notificador;

    @MockitoBean
    protected OllamaClient ollama;

    protected static String unico(String prefixo) {
        return prefixo + SEQUENCIA.incrementAndGet();
    }

    protected Resposta chamar(String metodo, String caminho, String token, Object corpo) throws Exception {
        MockHttpServletRequestBuilder req = switch (metodo) {
            case "GET" -> MockMvcRequestBuilders.get(caminho);
            case "POST" -> MockMvcRequestBuilders.post(caminho);
            case "PUT" -> MockMvcRequestBuilders.put(caminho);
            case "DELETE" -> MockMvcRequestBuilders.delete(caminho);
            case "PATCH" -> MockMvcRequestBuilders.patch(caminho);
            default -> throw new IllegalArgumentException(metodo);
        };
        if (token != null) {
            req.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (corpo != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corpo));
        }
        MvcResult resultado = mvc.perform(req).andReturn();
        String conteudo = resultado.getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode no = conteudo.isBlank() ? json.nullNode() : json.readTree(conteudo);
        return new Resposta(resultado.getResponse().getStatus(), no, conteudo);
    }

    protected Resposta get(String caminho, String token) throws Exception {
        return chamar("GET", caminho, token, null);
    }

    protected Resposta post(String caminho, String token, Object corpo) throws Exception {
        return chamar("POST", caminho, token, corpo);
    }

    protected Resposta put(String caminho, String token, Object corpo) throws Exception {
        return chamar("PUT", caminho, token, corpo);
    }

    protected Resposta delete(String caminho, String token) throws Exception {
        return chamar("DELETE", caminho, token, null);
    }

    protected JsonNode login(String usuario, String senha) throws Exception {
        Resposta r = post("/api/auth/login", null, Map.of("username", usuario, "password", senha));
        r.esperar(200);
        return r.corpo();
    }

    protected String tokenAdmin() throws Exception {
        return login(ADMIN_LOGIN, ADMIN_SENHA).get("accessToken").asString();
    }

    protected Usuario criarUsuario(String perfil) throws Exception {
        String login = unico(perfil.toLowerCase() + ".");
        Resposta r = post("/api/usuarios", tokenAdmin(), Map.of(
                "nome", "Usuário " + login,
                "login", login,
                "email", login + "@meuconcurso.test",
                "senha", SENHA_PADRAO,
                "perfis", List.of(perfil)));
        r.esperar(201);
        JsonNode sessao = login(login, SENHA_PADRAO);
        return new Usuario(r.corpo().get("id").asLong(), login, login + "@meuconcurso.test",
                sessao.get("accessToken").asString(), sessao.get("refreshToken").asString());
    }

    protected long criarConcurso(String token, String tipo, String banca, String orgao, int ano) throws Exception {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("referencia", unico("REF-"));
        corpo.put("tipo", tipo);
        corpo.put("nome", "Concurso " + banca + " " + ano);
        corpo.put("banca", banca);
        corpo.put("orgao", orgao);
        corpo.put("anoProva", ano);
        return post("/api/concursos", token, corpo).esperar(201).id();
    }

    protected static Map<String, Object> alternativa(String codigo, boolean correta) {
        return Map.of("codigo", codigo, "texto", "Alternativa " + codigo, "correta", correta);
    }

    protected static Map<String, Object> questao(Long idConcurso, Integer numero, String origem, String tipo,
            String correcao, List<Map<String, Object>> alternativas) {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("idConcurso", idConcurso);
        corpo.put("numero", numero);
        corpo.put("origem", origem);
        corpo.put("tipo", tipo);
        corpo.put("tipoCorrecao", correcao);
        corpo.put("enunciado", "Enunciado " + unico("q"));
        corpo.put("disciplina", "Matemática");
        corpo.put("assunto", "Frações");
        corpo.put("dificuldade", "MEDIA");
        corpo.put("pontuacao", 1);
        corpo.put("alternativas", alternativas);
        return corpo;
    }

    protected JsonNode criarQuestaoPublicada(String token, String correcao, List<Map<String, Object>> alternativas)
            throws Exception {
        String tipo = "MANUAL".equals(correcao) ? "DISCURSIVA" : "OBJETIVA";
        long id = post("/api/questoes", token, questao(null, null, "AUTORAL", tipo, correcao, alternativas))
                .esperar(201).id();
        return post("/api/questoes/" + id + "/publicar", token, null).esperar(200).corpo();
    }

    protected long idAlternativa(JsonNode questao, String codigo) {
        for (JsonNode a : questao.get("alternativas")) {
            if (a.get("codigo").asString().equals(codigo)) {
                return a.get("id").asLong();
            }
        }
        throw new AssertionError("Alternativa " + codigo + " não encontrada");
    }

    protected long criarSimulado(String token, Map<String, Object> config, List<Long> questoes) throws Exception {
        Map<String, Object> corpo = new HashMap<>(Map.of("nome", unico("Simulado "), "selecao", "MANUAL"));
        corpo.putAll(config);
        long id = post("/api/simulados", token, corpo).esperar(201).id();
        for (Long idQuestao : questoes) {
            post("/api/simulados/" + id + "/questoes", token, Map.of("idQuestao", idQuestao)).esperar(201);
        }
        return id;
    }

    public record Usuario(Long id, String login, String email, String token, String refreshToken) {
    }

    public record Resposta(int status, JsonNode corpo, String texto) {

        public Resposta esperar(int esperado) {
            if (status != esperado) {
                throw new AssertionError("Status esperado " + esperado + " mas foi " + status + ": " + texto);
            }
            return this;
        }

        public long id() {
            return corpo.get("id").asLong();
        }
    }
}
