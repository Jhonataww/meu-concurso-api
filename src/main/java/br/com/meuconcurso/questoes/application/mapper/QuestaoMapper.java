package br.com.meuconcurso.questoes.application.mapper;

import java.util.List;

import br.com.meuconcurso.questoes.application.dto.ConcursoDtos.ConcursoRequest;
import br.com.meuconcurso.questoes.application.dto.ConcursoDtos.ConcursoResponse;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.AlternativaPublicaResponse;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.AlternativaRequest;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.AlternativaResponse;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.EstatisticaQuestaoResponse;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoPublicaResponse;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoResponse;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoResumoResponse;
import br.com.meuconcurso.questoes.domain.model.Alternativa;
import br.com.meuconcurso.questoes.domain.model.Concurso;
import br.com.meuconcurso.questoes.domain.model.Questao;
import br.com.meuconcurso.questoes.domain.repository.QuestaoEstatisticaView;

public final class QuestaoMapper {

    private QuestaoMapper() {
    }

    public static void copiar(ConcursoRequest r, Concurso c) {
        c.setReferencia(vazioComoNulo(r.referencia()));
        c.setTipo(r.tipo());
        c.setNome(r.nome().trim());
        c.setSigla(vazioComoNulo(r.sigla()));
        c.setOrgao(vazioComoNulo(r.orgao()));
        c.setBanca(vazioComoNulo(r.banca()));
        c.setEdital(vazioComoNulo(r.edital()));
        c.setAnoExercicio(r.anoExercicio());
        c.setAnoProva(r.anoProva());
        c.setDataProva(r.dataProva());
        c.setDescricao(r.descricao());
        c.setUrlEdital(vazioComoNulo(r.urlEdital()));
    }

    public static ConcursoResponse paraResponse(Concurso c) {
        return new ConcursoResponse(c.getId(), c.getReferencia(), c.getTipo(), c.getNome(), c.getSigla(),
                c.getOrgao(), c.getBanca(), c.getEdital(), c.getAnoExercicio(), c.getAnoProva(), c.getDataProva(),
                c.getDescricao(), c.getUrlEdital(), c.getStatus(), c.getDataInclusao(), c.getDataAtualizacao(),
                c.getVersao());
    }

    public static void copiar(AlternativaRequest r, Alternativa a, int ordemPadrao) {
        a.setCodigo(r.codigo());
        a.setOrdem(r.ordem() == null ? ordemPadrao : r.ordem());
        a.setTexto(r.texto());
        a.setCorreta(Boolean.TRUE.equals(r.correta()));
        a.setJustificativa(r.justificativa());
    }

    public static AlternativaResponse paraResponse(Alternativa a) {
        return new AlternativaResponse(a.getId(), a.getCodigo(), a.getOrdem(), a.getTexto(), a.isCorreta(),
                a.getJustificativa());
    }

    public static AlternativaPublicaResponse paraPublica(Alternativa a) {
        return new AlternativaPublicaResponse(a.getId(), a.getCodigo(), a.getOrdem(), a.getTexto());
    }

    public static QuestaoResumoResponse paraResumo(Questao q) {
        return new QuestaoResumoResponse(q.getId(), idConcurso(q), q.getOrigem(), q.getCaderno(), q.getNumero(),
                q.getTipo(), q.getTipoCorrecao(), q.getEnunciado(), q.getDisciplina(), q.getAssunto(),
                q.getDificuldade(), q.getPontuacao(), q.getStatus());
    }

    public static QuestaoResponse paraResponse(Questao q, List<Alternativa> alternativas) {
        return new QuestaoResponse(q.getId(), idConcurso(q), q.getOrigem(), q.getCaderno(), q.getNumero(),
                q.getCodigoOrigem(), q.getTipo(), q.getTipoCorrecao(), q.getEnunciado(), q.getTextoBase(),
                q.getDisciplina(), q.getAssunto(), q.getDificuldade(), q.getPontuacao(), q.getResolucao(),
                q.getAnaliseProfessor(), q.getAnaliseIa(), q.getStatusAnaliseIa(), q.getModeloIa(),
                q.getDataAnaliseIa(), q.getStatus(), q.getFonte(), q.getUrlFonte(), q.getDataInclusao(),
                q.getDataAtualizacao(), q.getVersao(),
                alternativas.stream().map(QuestaoMapper::paraResponse).toList());
    }

    public static QuestaoPublicaResponse paraPublica(Questao q, List<Alternativa> alternativas) {
        return new QuestaoPublicaResponse(q.getId(), idConcurso(q), q.getOrigem(), q.getCaderno(), q.getNumero(),
                q.getTipo(), q.getTipoCorrecao(), q.getEnunciado(), q.getTextoBase(), q.getDisciplina(),
                q.getAssunto(), q.getDificuldade(), q.getPontuacao(), q.getStatus(), q.getFonte(),
                alternativas.stream().map(QuestaoMapper::paraPublica).toList());
    }

    public static EstatisticaQuestaoResponse paraResponse(QuestaoEstatisticaView v) {
        return new EstatisticaQuestaoResponse(v.getIdQuestao(), zero(v.getQtRespostas()), zero(v.getQtAcertos()),
                zero(v.getQtErros()), zero(v.getQtNaoRespondidas()), zero(v.getQtAlunosAcertaram()),
                zero(v.getQtAlunosErraram()), v.getPcAcerto());
    }

    public static String vazioComoNulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private static Long idConcurso(Questao q) {
        return q.getConcurso() == null ? null : q.getConcurso().getId();
    }

    private static long zero(Long valor) {
        return valor == null ? 0L : valor;
    }
}
