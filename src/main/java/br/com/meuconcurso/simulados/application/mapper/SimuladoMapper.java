package br.com.meuconcurso.simulados.application.mapper;

import br.com.meuconcurso.simulados.application.dto.SimuladoDtos.SimuladoQuestaoResponse;
import br.com.meuconcurso.simulados.application.dto.SimuladoDtos.SimuladoRequest;
import br.com.meuconcurso.simulados.application.dto.SimuladoDtos.SimuladoResponse;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.TentativaResumoResponse;
import br.com.meuconcurso.simulados.domain.model.Simulado;
import br.com.meuconcurso.simulados.domain.model.SimuladoQuestao;
import br.com.meuconcurso.simulados.domain.model.Tentativa;
import br.com.meuconcurso.simulados.domain.model.TipoSimulado;

public final class SimuladoMapper {

    private SimuladoMapper() {
    }

    public static void copiar(SimuladoRequest r, Simulado s) {
        s.setNome(r.nome().trim());
        s.setDescricao(r.descricao());
        s.setTipo(r.tipo() == null ? TipoSimulado.TREINO : r.tipo());
        s.setSelecao(r.selecao());
        s.setTempoLimiteMinutos(r.tempoLimiteMinutos());
        s.setTentativasPermitidas(r.tentativasPermitidas());
        s.setQuestoesSortear(r.questoesSortear());
        s.setExibirGabarito(Boolean.TRUE.equals(r.exibirGabarito()));
        s.setDisponivelInicio(r.disponivelInicio());
        s.setDisponivelFim(r.disponivelFim());
    }

    public static SimuladoResponse paraResponse(Simulado s) {
        return new SimuladoResponse(s.getId(), s.getNome(), s.getDescricao(), s.getTipo(), s.getSelecao(),
                s.getStatus(), s.getTempoLimiteMinutos(), s.getTentativasPermitidas(), s.getQuestoesSortear(),
                s.isExibirGabarito(), s.getIdUsuarioCriacao(), s.getDisponivelInicio(), s.getDisponivelFim(),
                s.getDataInclusao(), s.getDataAtualizacao(), s.getVersao());
    }

    public static SimuladoQuestaoResponse paraResponse(SimuladoQuestao sq) {
        return new SimuladoQuestaoResponse(sq.getId(), sq.getQuestao().getId(), sq.getOrdem(), sq.getPontos(),
                sq.getQuestao().getEnunciado(), sq.getQuestao().getDisciplina(), sq.getQuestao().getAssunto(),
                sq.getQuestao().getStatus());
    }

    public static TentativaResumoResponse paraResumo(Tentativa t) {
        return new TentativaResumoResponse(t.getId(), t.getSimulado().getId(), t.getSimulado().getNome(),
                t.getIdUsuario(), t.getStatus(), t.getInicio(), t.getFinalizacao(), t.getAcertos(), t.getErros(),
                t.getNaoRespondidas(), t.getPendentesCorrecao(), t.getPontuacao(), t.getPercentual());
    }
}
