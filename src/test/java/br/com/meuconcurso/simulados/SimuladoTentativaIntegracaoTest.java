package br.com.meuconcurso.simulados;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import br.com.meuconcurso.simulados.application.dto.TentativaDtos.InicioTentativa;
import br.com.meuconcurso.simulados.application.usecase.TentativaService;
import br.com.meuconcurso.support.IntegracaoBase;
import tools.jackson.databind.JsonNode;

class SimuladoTentativaIntegracaoTest extends IntegracaoBase {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TentativaService tentativaService;

    String professor;
    Usuario aluno;

    @BeforeEach
    void preparar() throws Exception {
        professor = criarUsuario("PROFESSOR").token();
        aluno = criarUsuario("ALUNO");
    }

    private JsonNode unica() throws Exception {
        return criarQuestaoPublicada(professor, "UNICA", List.of(alternativa("A", true), alternativa("B", false),
                alternativa("C", false)));
    }

    private JsonNode multipla() throws Exception {
        return criarQuestaoPublicada(professor, "MULTIPLA", List.of(alternativa("A", true), alternativa("B", true),
                alternativa("C", false)));
    }

    private JsonNode discursiva() throws Exception {
        return criarQuestaoPublicada(professor, "MANUAL", List.of());
    }

    private long publicado(Map<String, Object> config, List<Long> questoes) throws Exception {
        long id = criarSimulado(professor, config, questoes);
        post("/api/simulados/" + id + "/publicar", professor, null).esperar(200);
        return id;
    }

    private Resposta iniciar(String token, long simulado) throws Exception {
        return post("/api/simulados/" + simulado + "/iniciar", token, null);
    }

    private Resposta responder(String token, long tentativa, long questao, List<Long> alternativas, String texto)
            throws Exception {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("idQuestao", questao);
        corpo.put("alternativas", alternativas);
        corpo.put("respostaTexto", texto);
        corpo.put("tempoGastoSegundos", 5);
        return post("/api/tentativas/" + tentativa + "/respostas", token, corpo);
    }

    private static List<Long> idsQuestoes(JsonNode tentativa) {
        List<Long> ids = new ArrayList<>();
        tentativa.get("questoes").forEach(q -> ids.add(q.get("idQuestao").asLong()));
        return ids;
    }

    @Test
    void selecaoManualPreservaOrdemEPontuacaoSemRevelarGabarito() throws Exception {
        JsonNode q1 = unica();
        JsonNode q2 = multipla();
        JsonNode q3 = unica();
        long simulado = criarSimulado(professor, Map.of(), List.of(q1.get("id").asLong(), q2.get("id").asLong()));
        post("/api/simulados/" + simulado + "/questoes", professor, Map.of("idQuestao", q3.get("id").asLong(),
                "pontos", 2.5)).esperar(201);
        post("/api/simulados/" + simulado + "/questoes", professor, Map.of("idQuestao", q3.get("id").asLong()))
                .esperar(409);
        iniciar(aluno.token(), simulado).esperar(422);
        post("/api/simulados/" + simulado + "/publicar", professor, null).esperar(200);
        post("/api/simulados/" + simulado + "/questoes", professor, Map.of("idQuestao", unica().get("id").asLong()))
                .esperar(422);
        get("/api/simulados/" + simulado + "/questoes", aluno.token()).esperar(403);

        var inicio = iniciar(aluno.token(), simulado).esperar(201);
        JsonNode tentativa = inicio.corpo();
        assertThat(idsQuestoes(tentativa)).containsExactly(q1.get("id").asLong(), q2.get("id").asLong(),
                q3.get("id").asLong());
        assertThat(tentativa.get("questoes").get(2).get("ordem").asInt()).isEqualTo(3);
        assertThat(tentativa.get("questoes").get(2).get("pontos").decimalValue()).isEqualByComparingTo("2.5");
        assertThat(tentativa.get("status").asString()).isEqualTo("EM_ANDAMENTO");
        assertThat(tentativa.get("gabaritoLiberado").asBoolean()).isFalse();
        assertThat(inicio.texto()).doesNotContain("\"correta\"").doesNotContain("justificativa")
                .doesNotContain("resolucao");
    }

    @Test
    void sorteioAleatorioPersisteSelecaoEOrdemERetomaTentativa() throws Exception {
        List<Long> pool = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            pool.add(unica().get("id").asLong());
        }
        long simulado = criarSimulado(professor, Map.of("selecao", "ALEATORIA", "questoesSortear", 10), pool);
        post("/api/simulados/" + simulado + "/publicar", professor, null).esperar(422);
        put("/api/simulados/" + simulado, professor, Map.of("nome", "Aleatório", "selecao", "ALEATORIA",
                "questoesSortear", 3)).esperar(200);
        post("/api/simulados/" + simulado + "/publicar", professor, null).esperar(200);

        JsonNode tentativa = iniciar(aluno.token(), simulado).esperar(201).corpo();
        List<Long> sorteadas = idsQuestoes(tentativa);
        assertThat(sorteadas).hasSize(3).doesNotHaveDuplicates();
        assertThat(pool).containsAll(sorteadas);

        long id = tentativa.get("id").asLong();
        assertThat(idsQuestoes(get("/api/tentativas/" + id, aluno.token()).esperar(200).corpo()))
                .containsExactlyElementsOf(sorteadas);
        JsonNode retomada = iniciar(aluno.token(), simulado).esperar(200).corpo();
        assertThat(retomada.get("id").asLong()).isEqualTo(id);
        assertThat(idsQuestoes(retomada)).containsExactlyElementsOf(sorteadas);
    }

    @Test
    void controlaLimiteDeTentativas() throws Exception {
        long simulado = publicado(Map.of("tentativasPermitidas", 1), List.of(unica().get("id").asLong()));
        long tentativa = iniciar(aluno.token(), simulado).esperar(201).id();
        post("/api/tentativas/" + tentativa + "/finalizar", aluno.token(), null).esperar(200);
        var bloqueada = iniciar(aluno.token(), simulado).esperar(422);
        assertThat(bloqueada.corpo().get("detail").asString()).contains("Limite");
        iniciar(criarUsuario("ALUNO").token(), simulado).esperar(201);
    }

    @Test
    void inicioConcorrenteCriaUmaUnicaTentativa() throws Exception {
        long simulado = publicado(Map.of("tentativasPermitidas", 1), List.of(unica().get("id").asLong()));
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject(String.valueOf(aluno.id()))
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
        JwtAuthenticationToken autenticacao = new JwtAuthenticationToken(jwt,
                AuthorityUtils.createAuthorityList("ROLE_ALUNO"));

        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<InicioTentativa>> tarefas = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                tarefas.add(() -> {
                    SecurityContextHolder.getContext().setAuthentication(autenticacao);
                    try {
                        return tentativaService.iniciar(simulado);
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                });
            }
            Set<Long> ids = new HashSet<>();
            int novas = 0;
            for (Future<InicioTentativa> f : pool.invokeAll(tarefas)) {
                InicioTentativa inicio = f.get();
                ids.add(inicio.tentativa().id());
                novas += inicio.nova() ? 1 : 0;
            }
            assertThat(ids).hasSize(1);
            assertThat(novas).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }
        Integer total = jdbc.queryForObject(
                "select count(*) from tab_tentativa where id_simulado = ? and id_usuario = ?", Integer.class,
                simulado, aluno.id());
        assertThat(total).isEqualTo(1);
    }

    @Test
    void corrigeAutomaticamenteECalculaPercentual() throws Exception {
        JsonNode u1 = unica();
        JsonNode u2 = unica();
        JsonNode m1 = multipla();
        JsonNode m2 = multipla();
        JsonNode branco = unica();
        long simulado = publicado(Map.of("exibirGabarito", true), List.of(u1.get("id").asLong(),
                u2.get("id").asLong(), m1.get("id").asLong(), m2.get("id").asLong(), branco.get("id").asLong()));
        long t = iniciar(aluno.token(), simulado).esperar(201).id();

        responder(aluno.token(), t, u1.get("id").asLong(), List.of(idAlternativa(u1, "A")), null).esperar(200);
        responder(aluno.token(), t, u2.get("id").asLong(), List.of(idAlternativa(u2, "B")), null).esperar(200);
        responder(aluno.token(), t, m1.get("id").asLong(), List.of(idAlternativa(m1, "B"), idAlternativa(m1, "A")),
                null).esperar(200);
        responder(aluno.token(), t, m2.get("id").asLong(), List.of(idAlternativa(m2, "A")), null).esperar(200);

        JsonNode resultado = post("/api/tentativas/" + t + "/finalizar", aluno.token(), null).esperar(200).corpo();
        assertThat(resultado.get("status").asString()).isEqualTo("CONCLUIDA");
        assertThat(resultado.get("acertos").asInt()).isEqualTo(2);
        assertThat(resultado.get("erros").asInt()).isEqualTo(2);
        assertThat(resultado.get("naoRespondidas").asInt()).isEqualTo(1);
        assertThat(resultado.get("pendentesCorrecao").asInt()).isZero();
        assertThat(resultado.get("pontuacao").decimalValue()).isEqualByComparingTo("2.00");
        assertThat(resultado.get("percentual").decimalValue()).isEqualByComparingTo("40.00");
        assertThat(resultado.get("finalizacao").isNull()).isFalse();
        assertThat(resultado.get("gabaritoLiberado").asBoolean()).isTrue();
        assertThat(resultado.get("questoes").get(0).get("correta").asBoolean()).isTrue();
        assertThat(resultado.get("questoes").get(1).get("correta").asBoolean()).isFalse();
        assertThat(resultado.get("questoes").get(4).has("correta")).isFalse();

        responder(aluno.token(), t, u2.get("id").asLong(), List.of(idAlternativa(u2, "A")), null).esperar(422);
        post("/api/tentativas/" + t + "/finalizar", aluno.token(), null).esperar(422);
    }

    @Test
    void registraAlternativasERespostasEmBranco() throws Exception {
        JsonNode u = unica();
        JsonNode m = multipla();
        long simulado = publicado(Map.of(), List.of(u.get("id").asLong(), m.get("id").asLong()));
        long t = iniciar(aluno.token(), simulado).esperar(201).id();

        var marcada = responder(aluno.token(), t, m.get("id").asLong(),
                List.of(idAlternativa(m, "A"), idAlternativa(m, "C")), null).esperar(200).corpo();
        assertThat(marcada.get("respondida").asBoolean()).isTrue();
        assertThat(marcada.get("alternativasSelecionadas")).hasSize(2);

        var trocada = responder(aluno.token(), t, m.get("id").asLong(), List.of(idAlternativa(m, "B")), null)
                .esperar(200).corpo();
        assertThat(trocada.get("alternativasSelecionadas")).hasSize(1);
        assertThat(trocada.get("tempoGastoSegundos").asInt()).isEqualTo(10);

        var limpa = responder(aluno.token(), t, m.get("id").asLong(), List.of(), null).esperar(200).corpo();
        assertThat(limpa.get("respondida").asBoolean()).isFalse();

        JsonNode tentativa = get("/api/tentativas/" + t, aluno.token()).esperar(200).corpo();
        assertThat(tentativa.get("questoes").get(1).get("respondida").asBoolean()).isFalse();
        assertThat(tentativa.get("questoes").get(1).get("alternativasSelecionadas")).isEmpty();
        Integer linhas = jdbc.queryForObject("select count(*) from tab_resposta_questao where id_tentativa = ?",
                Integer.class, t);
        assertThat(linhas).isEqualTo(2);
    }

    @Test
    void rejeitaRespostasInvalidas() throws Exception {
        JsonNode u = unica();
        JsonNode outra = unica();
        long simulado = publicado(Map.of(), List.of(u.get("id").asLong()));
        long t = iniciar(aluno.token(), simulado).esperar(201).id();

        responder(aluno.token(), t, u.get("id").asLong(), List.of(idAlternativa(outra, "A")), null).esperar(422);
        responder(aluno.token(), t, u.get("id").asLong(), List.of(idAlternativa(u, "A"), idAlternativa(u, "B")),
                null).esperar(422);
        responder(aluno.token(), t, u.get("id").asLong(), List.of(idAlternativa(u, "A"), idAlternativa(u, "A")),
                null).esperar(422);
        responder(aluno.token(), t, outra.get("id").asLong(), List.of(idAlternativa(outra, "A")), null).esperar(422);
        responder(aluno.token(), t, u.get("id").asLong(), List.of(), "texto em objetiva").esperar(422);

        Usuario intruso = criarUsuario("ALUNO");
        responder(intruso.token(), t, u.get("id").asLong(), List.of(idAlternativa(u, "A")), null).esperar(404);
        get("/api/tentativas/" + t, intruso.token()).esperar(404);
        post("/api/tentativas/" + t + "/finalizar", intruso.token(), null).esperar(404);
        get("/api/tentativas/" + t, professor).esperar(200);
    }

    @Test
    void discursivaAguardaCorrecaoManualENaoContaComoErro() throws Exception {
        JsonNode d = discursiva();
        JsonNode u = unica();
        long simulado = publicado(Map.of(), List.of(d.get("id").asLong(), u.get("id").asLong()));
        long t = iniciar(aluno.token(), simulado).esperar(201).id();

        responder(aluno.token(), t, d.get("id").asLong(), List.of(idAlternativa(u, "A")), null).esperar(422);
        responder(aluno.token(), t, d.get("id").asLong(), null, "Minha resposta dissertativa").esperar(200);
        responder(aluno.token(), t, u.get("id").asLong(), List.of(idAlternativa(u, "A")), null).esperar(200);

        JsonNode finalizada = post("/api/tentativas/" + t + "/finalizar", aluno.token(), null).esperar(200).corpo();
        assertThat(finalizada.get("status").asString()).isEqualTo("AGUARDANDO_CORRECAO");
        assertThat(finalizada.get("pendentesCorrecao").asInt()).isEqualTo(1);
        assertThat(finalizada.get("erros").asInt()).isZero();
        assertThat(finalizada.get("percentual").decimalValue()).isEqualByComparingTo("50.00");

        var pendentes = get("/api/tentativas/pendentes-correcao?size=200", professor).esperar(200).corpo();
        boolean listada = false;
        for (JsonNode p : pendentes.get("conteudo")) {
            listada |= p.get("id").asLong() == t;
        }
        assertThat(listada).isTrue();
        get("/api/tentativas/pendentes-correcao", aluno.token()).esperar(403);

        long idResposta = finalizada.get("questoes").get(0).get("idResposta").asLong();
        long idRespostaObjetiva = finalizada.get("questoes").get(1).get("idResposta").asLong();
        put("/api/tentativas/" + t + "/respostas/" + idResposta + "/correcao", aluno.token(),
                Map.of("correta", true)).esperar(403);
        put("/api/tentativas/" + t + "/respostas/" + idRespostaObjetiva + "/correcao", professor,
                Map.of("correta", true)).esperar(422);

        JsonNode corrigida = put("/api/tentativas/" + t + "/respostas/" + idResposta + "/correcao", professor,
                Map.of("correta", true, "feedback", "Muito bem")).esperar(200).corpo();
        assertThat(corrigida.get("status").asString()).isEqualTo("CONCLUIDA");
        assertThat(corrigida.get("acertos").asInt()).isEqualTo(2);
        assertThat(corrigida.get("percentual").decimalValue()).isEqualByComparingTo("100.00");
        assertThat(corrigida.get("questoes").get(0).get("feedbackCorrecao").asString()).isEqualTo("Muito bem");

        Map<String, Object> avaliacao = jdbc.queryForMap(
                "select id_usuario_avaliador, dt_avaliacao_manual from tab_resposta_questao where id_resposta = ?",
                idResposta);
        assertThat(avaliacao.get("id_usuario_avaliador")).isNotNull();
        assertThat(avaliacao.get("dt_avaliacao_manual")).isNotNull();
        put("/api/tentativas/" + t + "/respostas/" + idResposta + "/correcao", professor,
                Map.of("correta", false)).esperar(422);
    }

    @Test
    void gabaritoPermaneceProtegidoQuandoNaoLiberado() throws Exception {
        JsonNode u = unica();
        long simulado = publicado(Map.of("exibirGabarito", false), List.of(u.get("id").asLong()));
        long t = iniciar(aluno.token(), simulado).esperar(201).id();
        responder(aluno.token(), t, u.get("id").asLong(), List.of(idAlternativa(u, "A")), null).esperar(200);
        var finalizada = post("/api/tentativas/" + t + "/finalizar", aluno.token(), null).esperar(200);
        assertThat(finalizada.corpo().get("acertos").asInt()).isEqualTo(1);
        assertThat(finalizada.texto()).doesNotContain("\"correta\"").doesNotContain("justificativa");
        assertThat(get("/api/tentativas/" + t, aluno.token()).texto()).doesNotContain("\"correta\"");
        assertThat(get("/api/tentativas/" + t, professor).texto()).contains("\"correta\"");
    }

    @Test
    void estatisticasConsideramApenasTentativasEnviadas() throws Exception {
        JsonNode q = unica();
        long id = q.get("id").asLong();
        long simulado = publicado(Map.of(), List.of(id));

        Usuario acertou = criarUsuario("ALUNO");
        Usuario errou = criarUsuario("ALUNO");
        Usuario branco = criarUsuario("ALUNO");
        Usuario emAndamento = criarUsuario("ALUNO");
        long t1 = iniciar(acertou.token(), simulado).esperar(201).id();
        long t2 = iniciar(errou.token(), simulado).esperar(201).id();
        long t3 = iniciar(branco.token(), simulado).esperar(201).id();
        long t4 = iniciar(emAndamento.token(), simulado).esperar(201).id();
        responder(acertou.token(), t1, id, List.of(idAlternativa(q, "A")), null).esperar(200);
        responder(errou.token(), t2, id, List.of(idAlternativa(q, "C")), null).esperar(200);
        responder(emAndamento.token(), t4, id, List.of(idAlternativa(q, "A")), null).esperar(200);
        post("/api/tentativas/" + t1 + "/finalizar", acertou.token(), null).esperar(200);
        post("/api/tentativas/" + t2 + "/finalizar", errou.token(), null).esperar(200);
        post("/api/tentativas/" + t3 + "/finalizar", branco.token(), null).esperar(200);

        JsonNode e = get("/api/questoes/" + id + "/estatisticas", professor).esperar(200).corpo();
        assertThat(e.get("qtRespostas").asLong()).isEqualTo(2);
        assertThat(e.get("qtAcertos").asLong()).isEqualTo(1);
        assertThat(e.get("qtErros").asLong()).isEqualTo(1);
        assertThat(e.get("qtNaoRespondidas").asLong()).isEqualTo(1);
        assertThat(e.get("qtAlunosAcertaram").asLong()).isEqualTo(1);
        assertThat(e.get("qtAlunosErraram").asLong()).isEqualTo(1);
        assertThat(e.get("pcAcerto").decimalValue()).isEqualByComparingTo("50.00");

        get("/api/questoes/" + id + "/estatisticas", aluno.token()).esperar(403);
        var lista = get("/api/questoes/estatisticas?size=5", professor).esperar(200).corpo();
        assertThat(lista.get("conteudo")).isNotEmpty();
    }

    @Test
    void questaoRespondidaPreservaHistorico() throws Exception {
        JsonNode q = unica();
        long id = q.get("id").asLong();
        long simulado = publicado(Map.of(), List.of(id));
        iniciar(aluno.token(), simulado).esperar(201);

        Map<String, Object> corpo = new HashMap<>(questao(null, null, "AUTORAL", "OBJETIVA", "UNICA", null));
        corpo.put("enunciado", "Enunciado alterado");
        put("/api/questoes/" + id, professor, corpo).esperar(409);
        put("/api/questoes/" + id + "/alternativas/" + idAlternativa(q, "A"), professor,
                Map.of("codigo", "A", "texto", "x", "correta", false)).esperar(409);
        delete("/api/questoes/" + id + "/alternativas/" + idAlternativa(q, "C"), professor).esperar(409);

        Map<String, Object> metadados = new HashMap<>(corpo);
        metadados.put("enunciado", q.get("enunciado").asString());
        metadados.put("assunto", "Assunto revisado");
        var atualizada = put("/api/questoes/" + id, professor, metadados).esperar(200).corpo();
        assertThat(atualizada.get("assunto").asString()).isEqualTo("Assunto revisado");

        delete("/api/simulados/" + simulado, professor).esperar(409);
        delete("/api/questoes/" + id, professor).esperar(409);
    }

    @Test
    void respeitaDisponibilidadeDoSimulado() throws Exception {
        long encerrado = publicado(Map.of("disponivelInicio", Instant.now().minus(2, ChronoUnit.DAYS).toString(),
                "disponivelFim", Instant.now().minus(1, ChronoUnit.DAYS).toString()), List.of(unica().get("id").asLong()));
        iniciar(aluno.token(), encerrado).esperar(422);
        long futuro = publicado(Map.of("disponivelInicio", Instant.now().plus(1, ChronoUnit.DAYS).toString()),
                List.of(unica().get("id").asLong()));
        iniciar(aluno.token(), futuro).esperar(422);
        get("/api/simulados/" + futuro, aluno.token()).esperar(200);

        long rascunho = criarSimulado(professor, Map.of(), List.of(unica().get("id").asLong()));
        get("/api/simulados/" + rascunho, aluno.token()).esperar(404);
    }

    @Test
    void tempoEsgotadoFinalizaTentativaAutomaticamente() throws Exception {
        JsonNode u = unica();
        long simulado = publicado(Map.of("tempoLimiteMinutos", 1), List.of(u.get("id").asLong()));
        long t = iniciar(aluno.token(), simulado).esperar(201).id();
        responder(aluno.token(), t, u.get("id").asLong(), List.of(idAlternativa(u, "A")), null).esperar(200);
        jdbc.update("update tab_tentativa set dt_inicio = dt_inicio - interval '5 minutes' where id_tentativa = ?", t);
        jdbc.update("update tab_resposta_questao set dt_resposta = dt_resposta - interval '5 minutes' where id_tentativa = ?", t);

        var expirada = responder(aluno.token(), t, u.get("id").asLong(), List.of(idAlternativa(u, "B")), null)
                .esperar(422);
        assertThat(expirada.corpo().get("detail").asString()).contains("tempo limite");
        JsonNode tentativa = get("/api/tentativas/" + t, aluno.token()).esperar(200).corpo();
        assertThat(tentativa.get("status").asString()).isEqualTo("CONCLUIDA");
        assertThat(tentativa.get("acertos").asInt()).isEqualTo(1);
        assertThat(tentativa.get("tempoGastoSegundos").asInt()).isEqualTo(60);
    }

    @Test
    void historicoDoAluno() throws Exception {
        long simulado = publicado(Map.of(), List.of(unica().get("id").asLong()));
        long t = iniciar(aluno.token(), simulado).esperar(201).id();
        post("/api/tentativas/" + t + "/finalizar", aluno.token(), null).esperar(200);
        JsonNode historico = get("/api/tentativas?idSimulado=" + simulado, aluno.token()).esperar(200).corpo();
        assertThat(historico.get("totalElementos").asLong()).isEqualTo(1);
        assertThat(historico.get("conteudo").get(0).get("status").asString()).isEqualTo("CONCLUIDA");
        JsonNode outro = get("/api/tentativas", criarUsuario("ALUNO").token()).esperar(200).corpo();
        assertThat(outro.get("totalElementos").asLong()).isZero();
    }

    @Test
    void integridadeEntreQuestaoAlternativaSimuladoETentativa() throws Exception {
        JsonNode u = unica();
        JsonNode fora = unica();
        long simulado = publicado(Map.of(), List.of(u.get("id").asLong()));
        long t = iniciar(aluno.token(), simulado).esperar(201).id();
        Long idResposta = jdbc.queryForObject("select id_resposta from tab_resposta_questao where id_tentativa = ?",
                Long.class, t);

        assertThatThrownBy(() -> jdbc.update("""
                insert into tab_resposta_alternativa (id_resposta, id_questao, id_alternativa) values (?, ?, ?)
                """, idResposta, u.get("id").asLong(), idAlternativa(fora, "A")))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("""
                insert into tab_resposta_questao (id_tentativa, id_simulado, id_questao, nr_ordem_apresentacao)
                values (?, ?, ?, 2)
                """, t, simulado, fora.get("id").asLong()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("""
                insert into tab_resposta_questao (id_tentativa, id_simulado, id_questao, nr_ordem_apresentacao, fl_respondida, fl_correta)
                values (?, ?, ?, 3, false, true)
                """, t, simulado, u.get("id").asLong()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("delete from tab_tentativa where id_tentativa = ?", t))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
