package br.com.meuconcurso.simulados.application.dto;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.meuconcurso.questoes.domain.model.StatusQuestao;
import br.com.meuconcurso.simulados.domain.model.StatusSimulado;
import br.com.meuconcurso.simulados.domain.model.TipoSelecao;
import br.com.meuconcurso.simulados.domain.model.TipoSimulado;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class SimuladoDtos {

    private SimuladoDtos() {
    }

    public record SimuladoRequest(
            @NotBlank @Size(max = 200) String nome,
            String descricao,
            TipoSimulado tipo,
            @NotNull TipoSelecao selecao,
            @Positive Integer tempoLimiteMinutos,
            @Positive Integer tentativasPermitidas,
            @Positive Integer questoesSortear,
            Boolean exibirGabarito,
            Instant disponivelInicio,
            Instant disponivelFim) {
    }

    public record SimuladoResponse(
            Long id,
            String nome,
            String descricao,
            TipoSimulado tipo,
            TipoSelecao selecao,
            StatusSimulado status,
            Integer tempoLimiteMinutos,
            Integer tentativasPermitidas,
            Integer questoesSortear,
            boolean exibirGabarito,
            Long idUsuarioCriacao,
            Instant disponivelInicio,
            Instant disponivelFim,
            Instant dataInclusao,
            Instant dataAtualizacao,
            Integer versao) {
    }

    public record SimuladoQuestaoRequest(
            @NotNull Long idQuestao,
            @Min(1) Integer ordem,
            @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal pontos) {
    }

    public record AlterarSimuladoQuestaoRequest(
            @Min(1) Integer ordem,
            @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal pontos) {
    }

    public record SimuladoQuestaoResponse(
            Long id,
            Long idQuestao,
            Integer ordem,
            BigDecimal pontos,
            String enunciado,
            String disciplina,
            String assunto,
            StatusQuestao statusQuestao) {
    }
}
