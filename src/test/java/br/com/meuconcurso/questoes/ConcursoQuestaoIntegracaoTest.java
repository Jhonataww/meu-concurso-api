package br.com.meuconcurso.questoes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import br.com.meuconcurso.questoes.infrastructure.client.OllamaClient.GerarResponse;
import br.com.meuconcurso.support.IntegracaoBase;
import tools.jackson.databind.JsonNode;

class ConcursoQuestaoIntegracaoTest extends IntegracaoBase {

    @Autowired
    JdbcTemplate jdbc;

    String professor;
    String aluno;

    @BeforeEach
    void preparar() throws Exception {
        professor = criarUsuario("PROFESSOR").token();
        aluno = criarUsuario("ALUNO").token();
    }

    @Test
    void cadastraEFiltraConcursosPorTipoBancaOrgaoEAno() throws Exception {
        String banca = unico("FADESP");
        long sefa = criarConcurso(professor, "CONCURSO_PUBLICO", banca, "SEFA/PA", 2023);
        criarConcurso(professor, "CONCURSO_PUBLICO", banca, "SEFAZ", 2024);
        criarConcurso(professor, "EXAME_NACIONAL", banca, "INEP", 2023);

        var porBanca = get("/api/concursos?banca=" + banca, aluno).esperar(200).corpo();
        assertThat(porBanca.get("totalElementos").asLong()).isEqualTo(3);

        var filtrado = get("/api/concursos?banca=" + banca + "&tipo=CONCURSO_PUBLICO&orgao=sefa/pa&ano=2023", aluno)
                .esperar(200).corpo();
        assertThat(filtrado.get("totalElementos").asLong()).isEqualTo(1);
        assertThat(filtrado.get("conteudo").get(0).get("id").asLong()).isEqualTo(sefa);
        assertThat(filtrado.get("conteudo").get(0).get("status").asString()).isEqualTo("RASCUNHO");
    }

    @Test
    void cicloDeVidaDoConcurso() throws Exception {
        long id = criarConcurso(professor, "VESTIBULAR", "CEBRASPE", "UFPA", 2022);
        post("/api/concursos/" + id + "/encerrar", professor, null).esperar(422);
        post("/api/concursos/" + id + "/publicar", professor, null).esperar(200);
        post("/api/concursos/" + id + "/encerrar", professor, null).esperar(200);
        var arquivado = post("/api/concursos/" + id + "/arquivar", professor, null).esperar(200).corpo();
        assertThat(arquivado.get("status").asString()).isEqualTo("ARQUIVADO");
        put("/api/concursos/" + id, professor, Map.of("tipo", "VESTIBULAR", "nome", "Novo", "anoProva", 2022))
                .esperar(422);
    }

    @Test
    void referenciaDeConcursoEUnica() throws Exception {
        String ref = unico("ENEM-");
        post("/api/concursos", professor, Map.of("referencia", ref, "tipo", "EXAME_NACIONAL", "nome", "ENEM",
                "anoProva", 2024)).esperar(201);
        post("/api/concursos", professor, Map.of("referencia", ref, "tipo", "EXAME_NACIONAL", "nome", "ENEM",
                "anoProva", 2024)).esperar(409);
    }

    @Test
    void questaoOficialExigeConcursoENumero() throws Exception {
        long concurso = criarConcurso(professor, "CONCURSO_PUBLICO", "FGV", "SEFAZ", 2024);
        post("/api/questoes", professor, questao(null, null, "PROVA_OFICIAL", "OBJETIVA", "UNICA", List.of()))
                .esperar(422);
        var criada = post("/api/questoes", professor, questao(concurso, 1, "PROVA_OFICIAL", "OBJETIVA", "UNICA",
                List.of(alternativa("A", true), alternativa("B", false)))).esperar(201).corpo();
        assertThat(criada.get("idConcurso").asLong()).isEqualTo(concurso);
        assertThat(criada.get("caderno").asString()).isEqualTo("UNICO");
        assertThat(criada.get("alternativas")).hasSize(2);

        post("/api/questoes", professor, questao(concurso, 1, "PROVA_OFICIAL", "OBJETIVA", "UNICA", List.of()))
                .esperar(409);

        var doConcurso = get("/api/concursos/" + concurso + "/questoes", professor).esperar(200).corpo();
        assertThat(doConcurso.get("totalElementos").asLong()).isEqualTo(1);
        var paraAluno = get("/api/concursos/" + concurso + "/questoes", aluno).esperar(200).corpo();
        assertThat(paraAluno.get("totalElementos").asLong()).isZero();
    }

    @Test
    void questaoAutoralNaoPrecisaDeConcurso() throws Exception {
        var criada = post("/api/questoes", professor, questao(null, null, "AUTORAL", "OBJETIVA", "UNICA",
                List.of(alternativa("A", false), alternativa("B", true), alternativa("C", false))))
                .esperar(201).corpo();
        assertThat(criada.get("idConcurso").isNull()).isTrue();
        assertThat(criada.get("status").asString()).isEqualTo("RASCUNHO");
    }

    @Test
    void cadastraOrdenaEValidaAlternativas() throws Exception {
        long id = post("/api/questoes", professor, questao(null, null, "AUTORAL", "OBJETIVA", "UNICA", List.of()))
                .esperar(201).id();
        long a = post("/api/questoes/" + id + "/alternativas", professor, alternativa("A", false)).esperar(201).id();
        long b = post("/api/questoes/" + id + "/alternativas", professor, alternativa("B", true)).esperar(201).id();
        long c = post("/api/questoes/" + id + "/alternativas", professor, alternativa("01", false)).esperar(201).id();
        post("/api/questoes/" + id + "/alternativas", professor, alternativa("A", false)).esperar(409);

        var ordenadas = put("/api/questoes/" + id + "/alternativas/ordem", professor,
                Map.of("idsNaOrdem", List.of(c, a, b))).esperar(200).corpo();
        assertThat(ordenadas.get(0).get("id").asLong()).isEqualTo(c);
        assertThat(ordenadas.get(0).get("ordem").asInt()).isEqualTo(1);
        assertThat(ordenadas.get(2).get("id").asLong()).isEqualTo(b);

        delete("/api/questoes/" + id + "/alternativas/" + a, professor).esperar(204);
        assertThat(get("/api/questoes/" + id + "/alternativas", professor).esperar(200).corpo()).hasSize(2);
    }

    @Test
    void gabaritoUnicoExigeExatamenteUmaCorreta() throws Exception {
        long nenhuma = post("/api/questoes", professor, questao(null, null, "AUTORAL", "OBJETIVA", "UNICA",
                List.of(alternativa("A", false), alternativa("B", false)))).esperar(201).id();
        long duas = post("/api/questoes", professor, questao(null, null, "AUTORAL", "OBJETIVA", "UNICA",
                List.of(alternativa("A", true), alternativa("B", true)))).esperar(201).id();
        long uma = post("/api/questoes", professor, questao(null, null, "AUTORAL", "OBJETIVA", "UNICA",
                List.of(alternativa("A", true), alternativa("B", false)))).esperar(201).id();

        var erro = post("/api/questoes/" + nenhuma + "/publicar", professor, null).esperar(422);
        assertThat(erro.corpo().get("detail").asString()).contains("exatamente 1 alternativa correta");
        post("/api/questoes/" + duas + "/publicar", professor, null).esperar(422);
        var publicada = post("/api/questoes/" + uma + "/publicar", professor, null).esperar(200).corpo();
        assertThat(publicada.get("status").asString()).isEqualTo("PUBLICADA");
    }

    @Test
    void multiplaSelecaoAceitaVariasCorretas() throws Exception {
        long id = post("/api/questoes", professor, questao(null, null, "AUTORAL", "OBJETIVA", "MULTIPLA",
                List.of(alternativa("A", true), alternativa("B", true), alternativa("C", false)))).esperar(201).id();
        post("/api/questoes/" + id + "/publicar", professor, null).esperar(200);

        long semCorreta = post("/api/questoes", professor, questao(null, null, "AUTORAL", "OBJETIVA", "MULTIPLA",
                List.of(alternativa("A", false), alternativa("B", false)))).esperar(201).id();
        post("/api/questoes/" + semCorreta + "/publicar", professor, null).esperar(422);
    }

    @Test
    void questaoDiscursivaUsaCorrecaoManualESemAlternativas() throws Exception {
        post("/api/questoes", professor, questao(null, null, "AUTORAL", "DISCURSIVA", "UNICA", List.of()))
                .esperar(422);
        post("/api/questoes", professor, questao(null, null, "AUTORAL", "CERTO_ERRADO", "MULTIPLA", List.of()))
                .esperar(422);
        long id = post("/api/questoes", professor, questao(null, null, "AUTORAL", "DISCURSIVA", "MANUAL", List.of()))
                .esperar(201).id();
        post("/api/questoes/" + id + "/alternativas", professor, alternativa("A", true)).esperar(422);
        post("/api/questoes/" + id + "/publicar", professor, null).esperar(200);
    }

    @Test
    void publicacaoExigeDisciplina() throws Exception {
        Map<String, Object> corpo = new java.util.HashMap<>(questao(null, null, "AUTORAL", "OBJETIVA", "UNICA",
                List.of(alternativa("A", true), alternativa("B", false))));
        corpo.remove("disciplina");
        long id = post("/api/questoes", professor, corpo).esperar(201).id();
        var erro = post("/api/questoes/" + id + "/publicar", professor, null).esperar(422);
        assertThat(erro.corpo().get("detail").asString()).contains("disciplina");
    }

    @Test
    void questaoPublicadaNaoPodeFicarInconsistente() throws Exception {
        JsonNode q = criarQuestaoPublicada(professor, "UNICA",
                List.of(alternativa("A", true), alternativa("B", false)));
        long id = q.get("id").asLong();
        long correta = idAlternativa(q, "A");
        put("/api/questoes/" + id + "/alternativas/" + correta, professor,
                Map.of("codigo", "A", "texto", "Agora errada", "correta", false)).esperar(422);
        var alternativas = get("/api/questoes/" + id + "/alternativas", professor).esperar(200).corpo();
        assertThat(alternativas.get(0).get("correta").asBoolean()).isTrue();
    }

    @Test
    void alunoNaoVeGabaritoNemQuestoesNaoPublicadas() throws Exception {
        JsonNode q = criarQuestaoPublicada(professor, "UNICA",
                List.of(alternativa("A", true), alternativa("B", false)));
        long rascunho = post("/api/questoes", professor, questao(null, null, "AUTORAL", "OBJETIVA", "UNICA",
                List.of())).esperar(201).id();

        var visao = get("/api/questoes/" + q.get("id").asLong(), aluno).esperar(200);
        assertThat(visao.texto()).doesNotContain("\"correta\"").doesNotContain("justificativa")
                .doesNotContain("resolucao").doesNotContain("analiseIa");
        var alternativas = get("/api/questoes/" + q.get("id").asLong() + "/alternativas", aluno).esperar(200);
        assertThat(alternativas.texto()).doesNotContain("\"correta\"");
        get("/api/questoes/" + rascunho, aluno).esperar(404);

        var lista = get("/api/questoes?status=RASCUNHO&disciplina=matemática", aluno).esperar(200).corpo();
        for (JsonNode item : lista.get("conteudo")) {
            assertThat(item.get("status").asString()).isEqualTo("PUBLICADA");
        }
        var visaoProfessor = get("/api/questoes/" + q.get("id").asLong(), professor).esperar(200);
        assertThat(visaoProfessor.texto()).contains("\"correta\":true");
    }

    @Test
    void buscaQuestoesPorDisciplinaAssuntoEDificuldade() throws Exception {
        String assunto = unico("Logaritmos ");
        Map<String, Object> corpo = new java.util.HashMap<>(questao(null, null, "AUTORAL", "OBJETIVA", "UNICA",
                List.of()));
        corpo.put("assunto", assunto);
        corpo.put("dificuldade", "DIFICIL");
        post("/api/questoes", professor, corpo).esperar(201);

        assertThat(get("/api/questoes?assunto=" + assunto, professor).corpo().get("totalElementos").asLong())
                .isEqualTo(1);
        assertThat(get("/api/questoes?assunto=" + assunto + "&dificuldade=FACIL", professor).corpo()
                .get("totalElementos").asLong()).isZero();
        assertThat(get("/api/questoes?assunto=" + assunto + "&dificuldade=DIFICIL&disciplina=Matemática", professor)
                .corpo().get("totalElementos").asLong()).isEqualTo(1);
    }

    @Test
    void anulacaoENovaVersao() throws Exception {
        JsonNode q = criarQuestaoPublicada(professor, "UNICA",
                List.of(alternativa("A", true), alternativa("B", false)));
        long id = q.get("id").asLong();
        var copia = post("/api/questoes/" + id + "/nova-versao", professor, null).esperar(201).corpo();
        assertThat(copia.get("id").asLong()).isNotEqualTo(id);
        assertThat(copia.get("status").asString()).isEqualTo("RASCUNHO");
        assertThat(copia.get("alternativas")).hasSize(2);

        var anulada = post("/api/questoes/" + id + "/anular", professor, null).esperar(200).corpo();
        assertThat(anulada.get("status").asString()).isEqualTo("ANULADA");
        put("/api/questoes/" + id + "/alternativas/" + idAlternativa(q, "B"), professor,
                Map.of("codigo", "B", "texto", "x", "correta", true)).esperar(409);
    }

    @Test
    void exclusaoSomenteSemHistorico() throws Exception {
        long rascunho = post("/api/questoes", professor, questao(null, null, "AUTORAL", "OBJETIVA", "UNICA",
                List.of(alternativa("A", true)))).esperar(201).id();
        delete("/api/questoes/" + rascunho, professor).esperar(204);
        get("/api/questoes/" + rascunho, professor).esperar(404);

        JsonNode publicada = criarQuestaoPublicada(professor, "UNICA",
                List.of(alternativa("A", true), alternativa("B", false)));
        delete("/api/questoes/" + publicada.get("id").asLong(), professor).esperar(409);

        long concurso = criarConcurso(professor, "OUTRO", "Banca", "Órgão", 2020);
        post("/api/questoes", professor, questao(concurso, 7, "PROVA_OFICIAL", "OBJETIVA", "UNICA", List.of()))
                .esperar(201);
        delete("/api/concursos/" + concurso, professor).esperar(409);
    }

    @Test
    void analiseComIaRegistraResultado() throws Exception {
        JsonNode q = criarQuestaoPublicada(professor, "UNICA",
                List.of(alternativa("A", true), alternativa("B", false)));
        when(ollama.gerar(any())).thenReturn(new GerarResponse("gemma4:e4b", "  Explicação da questão.  ", true));

        var analisada = post("/api/questoes/" + q.get("id").asLong() + "/analise-ia", professor, null)
                .esperar(200).corpo();
        assertThat(analisada.get("analiseIa").asString()).isEqualTo("Explicação da questão.");
        assertThat(analisada.get("statusAnaliseIa").asString()).isEqualTo("CONCLUIDA");
        assertThat(analisada.get("modeloIa").asString()).isEqualTo("gemma4:e4b");

        when(ollama.gerar(any())).thenThrow(new RuntimeException("offline"));
        post("/api/questoes/" + q.get("id").asLong() + "/analise-ia", professor, null).esperar(422);
        assertThat(get("/api/questoes/" + q.get("id").asLong(), professor).corpo().get("statusAnaliseIa").asString())
                .isEqualTo("ERRO");
        post("/api/questoes/" + q.get("id").asLong() + "/analise-ia", aluno, null).esperar(403);
    }

    @Test
    void constraintsDoBancoProtegemAIntegridade() throws Exception {
        List<String> invalidos = new ArrayList<>(List.of(
                "insert into tab_concurso (tp_avaliacao, nm_avaliacao, ano_prova) values ('INVALIDO', 'x', 2020)",
                "insert into tab_concurso (tp_avaliacao, nm_avaliacao, ano_prova) values ('OUTRO', 'x', 1800)",
                "insert into tab_questao (tp_origem, ds_enunciado) values ('PROVA_OFICIAL', 'sem concurso')",
                "insert into tab_questao (tp_origem, ds_enunciado, vl_pontuacao) values ('AUTORAL', 'x', -1)",
                "insert into tab_simulado (nm_simulado, tp_selecao, qt_questoes_sortear) values ('x', 'MANUAL', 3)",
                "insert into tab_simulado (nm_simulado, tp_selecao) values ('x', 'ALEATORIA')",
                "insert into tab_alternativa (id_questao, cd_alternativa, nr_ordem, ds_alternativa) values (-1, 'A', 1, 'x')"));
        for (String sql : invalidos) {
            assertThatThrownBy(() -> jdbc.update(sql)).as(sql).isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Test
    void professorSoAlteraOQueCriouEAdminAlteraTudo() throws Exception {
        String outroProfessor = criarUsuario("PROFESSOR").token();
        String admin = tokenAdmin();
        long concurso = criarConcurso(professor, "CONCURSO_PUBLICO", "Banca Autoria", "Órgão Autoria", 2025);
        long questao = post("/api/questoes", professor, questao(null, null, "AUTORAL", "OBJETIVA", "UNICA",
                List.of(alternativa("A", true), alternativa("B", false)))).esperar(201).id();
        long simulado = criarSimulado(professor, Map.of(), List.of());
        Map<String, Object> concursoAlterado = Map.of("tipo", "CONCURSO_PUBLICO", "nome", "Alterado", "anoProva", 2025);

        put("/api/concursos/" + concurso, outroProfessor, concursoAlterado).esperar(403);
        post("/api/concursos/" + concurso + "/publicar", outroProfessor, null).esperar(403);
        delete("/api/concursos/" + concurso, outroProfessor).esperar(403);
        post("/api/questoes/" + questao + "/publicar", outroProfessor, null).esperar(403);
        post("/api/questoes/" + questao + "/alternativas", outroProfessor, alternativa("C", false)).esperar(403);
        post("/api/questoes/" + questao + "/analise-ia", outroProfessor, null).esperar(403);
        delete("/api/questoes/" + questao, outroProfessor).esperar(403);
        post("/api/simulados/" + simulado + "/questoes", outroProfessor, Map.of("idQuestao", questao)).esperar(403);
        delete("/api/simulados/" + simulado, outroProfessor).esperar(403);

        get("/api/questoes/" + questao, outroProfessor).esperar(200);
        get("/api/concursos/" + concurso, outroProfessor).esperar(200);
        post("/api/questoes/" + questao + "/nova-versao", outroProfessor, null).esperar(201);

        put("/api/concursos/" + concurso, professor, concursoAlterado).esperar(200);
        delete("/api/simulados/" + simulado, admin).esperar(204);
        delete("/api/questoes/" + questao, admin).esperar(204);
        delete("/api/concursos/" + concurso, admin).esperar(204);
    }
}
