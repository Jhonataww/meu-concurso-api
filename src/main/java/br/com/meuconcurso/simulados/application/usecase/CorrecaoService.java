package br.com.meuconcurso.simulados.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.meuconcurso.questoes.domain.model.Alternativa;
import br.com.meuconcurso.questoes.domain.model.TipoCorrecao;
import br.com.meuconcurso.questoes.domain.repository.AlternativaRepository;
import br.com.meuconcurso.shared.application.dto.PaginaResponse;
import br.com.meuconcurso.shared.domain.exception.AcessoNegadoException;
import br.com.meuconcurso.shared.domain.exception.RecursoNaoEncontradoException;
import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;
import br.com.meuconcurso.shared.infrastructure.security.UsuarioAutenticado;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.CorrecaoManualRequest;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.TentativaResponse;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.TentativaResumoResponse;
import br.com.meuconcurso.simulados.application.mapper.MontadorTentativa;
import br.com.meuconcurso.simulados.application.mapper.SimuladoMapper;
import br.com.meuconcurso.simulados.domain.model.RespostaQuestao;
import br.com.meuconcurso.simulados.domain.model.StatusTentativa;
import br.com.meuconcurso.simulados.domain.model.Tentativa;
import br.com.meuconcurso.simulados.domain.repository.RespostaAlternativaRepository;
import br.com.meuconcurso.simulados.domain.repository.RespostaQuestaoRepository;
import br.com.meuconcurso.simulados.domain.repository.TentativaRepository;
import br.com.meuconcurso.simulados.domain.service.CalculadoraResultado;
import br.com.meuconcurso.simulados.domain.service.CorretorAutomatico;
import br.com.meuconcurso.simulados.domain.service.RegraPontuacao;

@Service
public class CorrecaoService {

    private final TentativaRepository tentativas;
    private final RespostaQuestaoRepository respostas;
    private final RespostaAlternativaRepository respostasAlternativas;
    private final AlternativaRepository alternativas;
    private final RegraPontuacao regraPontuacao;
    private final MontadorTentativa montador;
    private final UsuarioAutenticado usuario;
    private final Clock clock;

    public CorrecaoService(TentativaRepository tentativas, RespostaQuestaoRepository respostas,
            RespostaAlternativaRepository respostasAlternativas, AlternativaRepository alternativas,
            RegraPontuacao regraPontuacao, MontadorTentativa montador, UsuarioAutenticado usuario, Clock clock) {
        this.tentativas = tentativas;
        this.respostas = respostas;
        this.respostasAlternativas = respostasAlternativas;
        this.alternativas = alternativas;
        this.regraPontuacao = regraPontuacao;
        this.montador = montador;
        this.usuario = usuario;
        this.clock = clock;
    }

    @Transactional
    public TentativaResponse finalizar(Long idTentativa) {
        Tentativa tentativa = tentativas.bloquear(idTentativa)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tentativa", idTentativa));
        if (!tentativa.getIdUsuario().equals(usuario.id())) {
            throw new AcessoNegadoException("A tentativa pertence a outro usuário.");
        }
        finalizarBloqueada(tentativa, clock.instant());
        return montador.montar(tentativa, gabaritoLiberado(tentativa));
    }

    public void finalizarBloqueada(Tentativa tentativa, Instant agora) {
        tentativa.exigirEmAndamento();
        List<RespostaQuestao> lista = respostas.listarDaTentativa(tentativa.getId());
        corrigirObjetivas(lista);
        tentativa.finalizar(CalculadoraResultado.calcular(lista, regraPontuacao), agora);
        tentativas.saveAndFlush(tentativa);
    }

    @Transactional
    public TentativaResponse corrigirManual(Long idTentativa, Long idResposta, CorrecaoManualRequest request) {
        Tentativa tentativa = tentativas.bloquear(idTentativa)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tentativa", idTentativa));
        if (tentativa.getStatus() != StatusTentativa.AGUARDANDO_CORRECAO) {
            throw new RegraNegocioException("A tentativa não está aguardando correção manual.");
        }
        RespostaQuestao resposta = respostas.buscarPorId(idTentativa, idResposta)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Resposta", idResposta));
        if (resposta.getQuestao().getTipoCorrecao() != TipoCorrecao.MANUAL) {
            throw new RegraNegocioException("Somente questões de correção manual podem ser corrigidas manualmente.");
        }
        if (!resposta.isRespondida()) {
            throw new RegraNegocioException("A questão não foi respondida e não precisa de correção.");
        }
        resposta.registrarCorrecaoManual(request.correta(), request.feedback(), usuario.id(), clock.instant());
        respostas.saveAndFlush(resposta);
        tentativa.recalcularAposCorrecao(
                CalculadoraResultado.calcular(respostas.listarDaTentativa(idTentativa), regraPontuacao));
        tentativas.saveAndFlush(tentativa);
        return montador.montar(tentativa, true);
    }

    @Transactional(readOnly = true)
    public PaginaResponse<TentativaResumoResponse> pendentes(Pageable pageable) {
        return PaginaResponse.de(tentativas.findByStatus(StatusTentativa.AGUARDANDO_CORRECAO, pageable),
                SimuladoMapper::paraResumo);
    }

    public boolean gabaritoLiberado(Tentativa tentativa) {
        return usuario.ehEquipePedagogica()
                || (!tentativa.emAndamento() && tentativa.getSimulado().isExibirGabarito());
    }

    private void corrigirObjetivas(List<RespostaQuestao> lista) {
        List<Long> idsQuestao = lista.stream().map(r -> r.getQuestao().getId()).toList();
        List<Long> idsResposta = lista.stream().map(RespostaQuestao::getId).toList();
        if (idsQuestao.isEmpty()) {
            return;
        }
        Map<Long, Set<Long>> corretasPorQuestao = alternativas.findByQuestaoIdInOrderByOrdemAsc(idsQuestao).stream()
                .filter(Alternativa::isCorreta)
                .collect(Collectors.groupingBy(a -> a.getQuestao().getId(),
                        Collectors.mapping(Alternativa::getId, Collectors.toSet())));
        Map<Long, Set<Long>> selecionadasPorResposta = respostasAlternativas.listarDasRespostas(idsResposta).stream()
                .collect(Collectors.groupingBy(ra -> ra.getResposta().getId(),
                        Collectors.mapping(ra -> ra.getAlternativa().getId(), Collectors.toSet())));
        for (RespostaQuestao r : lista) {
            TipoCorrecao tipo = r.getQuestao().getTipoCorrecao();
            if (tipo == TipoCorrecao.MANUAL || !r.isRespondida()) {
                continue;
            }
            r.definirCorrecaoAutomatica(CorretorAutomatico.corrigir(tipo,
                    selecionadasPorResposta.getOrDefault(r.getId(), Set.of()),
                    corretasPorQuestao.getOrDefault(r.getQuestao().getId(), Set.of())));
        }
    }
}
