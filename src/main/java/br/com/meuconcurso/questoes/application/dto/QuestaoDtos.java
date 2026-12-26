package br.com.meuconcurso.questoes.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import br.com.meuconcurso.questoes.domain.model.DificuldadeQuestao;
import br.com.meuconcurso.questoes.domain.model.OrigemQuestao;
import br.com.meuconcurso.questoes.domain.model.StatusAnaliseIa;
import br.com.meuconcurso.questoes.domain.model.StatusQuestao;
import br.com.meuconcurso.questoes.domain.model.TipoCorrecao;
import br.com.meuconcurso.questoes.domain.model.TipoQuestao;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class QuestaoDtos {

    private QuestaoDtos() {
    }

    public record QuestaoRequest(
            Long idConcurso,
            @NotNull OrigemQuestao origem,
            @Size(max = 30) String caderno,
            @Positive Integer numero,
            @Size(max = 60) String codigoOrigem,
            @NotNull TipoQuestao tipo,
            @NotNull TipoCorrecao tipoCorrecao,
            @NotBlank String enunciado,
            String textoBase,
            @Size(max = 120) String disciplina,
            @Size(max = 150) String assunto,
            DificuldadeQuestao dificuldade,
            @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal pontuacao,
            String resolucao,
            String analiseProfessor,
            @Size(max = 500) String fonte,
            @Size(max = 1000) String urlFonte,
            List<@Valid AlternativaRequest> alternativas) {
    }

    public record AlternativaRequest(
            @NotBlank @Size(max = 10) String codigo,
            @Min(1) Integer ordem,
            @NotBlank String texto,
            @NotNull Boolean correta,
            String justificativa) {
    }

    public record ReordenarAlternativasRequest(@NotEmpty List<@NotNull Long> idsNaOrdem) {
    }

    public record QuestaoFiltro(
            Long idConcurso,
            String disciplina,
            String assunto,
            DificuldadeQuestao dificuldade,
            StatusQuestao status,
            TipoQuestao tipo,
            OrigemQuestao origem,
            String texto) {

        public QuestaoFiltro comStatus(StatusQuestao novoStatus) {
            return new QuestaoFiltro(idConcurso, disciplina, assunto, dificuldade, novoStatus, tipo, origem, texto);
        }
    }

    public record AnaliseIaRequest(@Size(max = 100) String modelo) {
    }

    public record QuestaoResumoResponse(
            Long id,
            Long idConcurso,
            OrigemQuestao origem,
            String caderno,
            Integer numero,
            TipoQuestao tipo,
            TipoCorrecao tipoCorrecao,
            String enunciado,
            String disciplina,
            String assunto,
            DificuldadeQuestao dificuldade,
            BigDecimal pontuacao,
            StatusQuestao status) {
    }

    public record AlternativaResponse(
            Long id,
            String codigo,
            Integer ordem,
            String texto,
            boolean correta,
            String justificativa) {
    }

    public record AlternativaPublicaResponse(Long id, String codigo, Integer ordem, String texto) {
    }

    public record QuestaoResponse(
            Long id,
            Long idConcurso,
            OrigemQuestao origem,
            String caderno,
            Integer numero,
            String codigoOrigem,
            TipoQuestao tipo,
            TipoCorrecao tipoCorrecao,
            String enunciado,
            String textoBase,
            String disciplina,
            String assunto,
            DificuldadeQuestao dificuldade,
            BigDecimal pontuacao,
            String resolucao,
            String analiseProfessor,
            String analiseIa,
            StatusAnaliseIa statusAnaliseIa,
            String modeloIa,
            Instant dataAnaliseIa,
            StatusQuestao status,
            String fonte,
            String urlFonte,
            Instant dataInclusao,
            Instant dataAtualizacao,
            Integer versao,
            List<AlternativaResponse> alternativas) {
    }

    public record QuestaoPublicaResponse(
            Long id,
            Long idConcurso,
            OrigemQuestao origem,
            String caderno,
            Integer numero,
            TipoQuestao tipo,
            TipoCorrecao tipoCorrecao,
            String enunciado,
            String textoBase,
            String disciplina,
            String assunto,
            DificuldadeQuestao dificuldade,
            BigDecimal pontuacao,
            StatusQuestao status,
            String fonte,
            List<AlternativaPublicaResponse> alternativas) {
    }

    public record EstatisticaQuestaoResponse(
            Long idQuestao,
            long qtRespostas,
            long qtAcertos,
            long qtErros,
            long qtNaoRespondidas,
            long qtAlunosAcertaram,
            long qtAlunosErraram,
            BigDecimal pcAcerto) {
    }
}
