package br.com.meuconcurso.questoes.application.dto;

import java.time.Instant;
import java.time.LocalDate;

import br.com.meuconcurso.questoes.domain.model.StatusConcurso;
import br.com.meuconcurso.questoes.domain.model.TipoAvaliacao;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ConcursoDtos {

    private ConcursoDtos() {
    }

    public record ConcursoRequest(
            @Size(max = 60) String referencia,
            @NotNull TipoAvaliacao tipo,
            @NotBlank @Size(max = 200) String nome,
            @Size(max = 30) String sigla,
            @Size(max = 200) String orgao,
            @Size(max = 200) String banca,
            @Size(max = 60) String edital,
            @Min(1900) @Max(9999) Integer anoExercicio,
            @NotNull @Min(1900) @Max(9999) Integer anoProva,
            LocalDate dataProva,
            String descricao,
            @Size(max = 1000) String urlEdital) {
    }

    public record ConcursoFiltro(
            TipoAvaliacao tipo,
            String banca,
            String orgao,
            Integer ano,
            StatusConcurso status,
            String texto) {
    }

    public record ConcursoResponse(
            Long id,
            String referencia,
            TipoAvaliacao tipo,
            String nome,
            String sigla,
            String orgao,
            String banca,
            String edital,
            Integer anoExercicio,
            Integer anoProva,
            LocalDate dataProva,
            String descricao,
            String urlEdital,
            StatusConcurso status,
            Instant dataInclusao,
            Instant dataAtualizacao,
            Integer versao) {
    }
}
