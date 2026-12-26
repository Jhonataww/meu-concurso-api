package br.com.meuconcurso.simulados.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import br.com.meuconcurso.questoes.domain.model.TipoCorrecao;
import br.com.meuconcurso.questoes.domain.model.TipoQuestao;
import br.com.meuconcurso.simulados.domain.model.StatusTentativa;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public final class TentativaDtos {

    private TentativaDtos() {
    }

    public record RespostaRequest(
            @NotNull Long idQuestao,
            @Size(max = 50) List<@NotNull Long> alternativas,
            String respostaTexto,
            @PositiveOrZero Integer tempoGastoSegundos) {
    }

    public record CorrecaoManualRequest(@NotNull Boolean correta, String feedback) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TentativaResponse(
            Long id,
            Long idSimulado,
            String nomeSimulado,
            StatusTentativa status,
            Instant inicio,
            Instant limite,
            Instant finalizacao,
            int acertos,
            int erros,
            int naoRespondidas,
            int pendentesCorrecao,
            BigDecimal pontuacao,
            BigDecimal percentual,
            Integer tempoGastoSegundos,
            boolean gabaritoLiberado,
            List<QuestaoTentativaResponse> questoes) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record QuestaoTentativaResponse(
            Long idResposta,
            Integer ordem,
            BigDecimal pontos,
            Long idQuestao,
            TipoQuestao tipo,
            TipoCorrecao tipoCorrecao,
            String enunciado,
            String textoBase,
            String disciplina,
            String assunto,
            List<AlternativaTentativaResponse> alternativas,
            boolean respondida,
            List<Long> alternativasSelecionadas,
            String respostaTexto,
            Instant dataResposta,
            Boolean correta,
            String feedbackCorrecao,
            String resolucao) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AlternativaTentativaResponse(
            Long id,
            String codigo,
            Integer ordem,
            String texto,
            Boolean correta,
            String justificativa) {
    }

    public record TentativaResumoResponse(
            Long id,
            Long idSimulado,
            String nomeSimulado,
            Long idUsuario,
            StatusTentativa status,
            Instant inicio,
            Instant finalizacao,
            int acertos,
            int erros,
            int naoRespondidas,
            int pendentesCorrecao,
            BigDecimal pontuacao,
            BigDecimal percentual) {
    }

    public record RespostaRegistradaResponse(
            Long idResposta,
            Long idQuestao,
            boolean respondida,
            List<Long> alternativasSelecionadas,
            String respostaTexto,
            Integer tempoGastoSegundos,
            Instant dataResposta) {
    }

    public record InicioTentativa(boolean nova, TentativaResponse tentativa) {
    }
}
