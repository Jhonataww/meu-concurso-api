package br.com.meuconcurso.simulados.application.usecase;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.meuconcurso.questoes.domain.model.StatusQuestao;
import br.com.meuconcurso.shared.application.dto.PaginaResponse;
import br.com.meuconcurso.shared.domain.exception.AcessoNegadoException;
import br.com.meuconcurso.shared.domain.exception.NaoAutenticadoException;
import br.com.meuconcurso.shared.domain.exception.RecursoNaoEncontradoException;
import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;
import br.com.meuconcurso.shared.infrastructure.security.UsuarioAutenticado;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.InicioTentativa;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.TentativaResponse;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.TentativaResumoResponse;
import br.com.meuconcurso.simulados.application.mapper.MontadorTentativa;
import br.com.meuconcurso.simulados.application.mapper.SimuladoMapper;
import br.com.meuconcurso.simulados.domain.model.RespostaQuestao;
import br.com.meuconcurso.simulados.domain.model.Simulado;
import br.com.meuconcurso.simulados.domain.model.SimuladoQuestao;
import br.com.meuconcurso.simulados.domain.model.StatusTentativa;
import br.com.meuconcurso.simulados.domain.model.Tentativa;
import br.com.meuconcurso.simulados.domain.model.TipoSelecao;
import br.com.meuconcurso.simulados.domain.repository.RespostaQuestaoRepository;
import br.com.meuconcurso.simulados.domain.repository.SimuladoQuestaoRepository;
import br.com.meuconcurso.simulados.domain.repository.SimuladoRepository;
import br.com.meuconcurso.simulados.domain.repository.TentativaRepository;

@Service
public class TentativaService {

    private static final EnumSet<StatusTentativa> CONTAM_NO_LIMITE = EnumSet.of(StatusTentativa.EM_ANDAMENTO,
            StatusTentativa.AGUARDANDO_CORRECAO, StatusTentativa.CONCLUIDA, StatusTentativa.EXPIRADA);

    private final SimuladoRepository simulados;
    private final SimuladoQuestaoRepository simuladoQuestoes;
    private final TentativaRepository tentativas;
    private final RespostaQuestaoRepository respostas;
    private final CorrecaoService correcao;
    private final MontadorTentativa montador;
    private final UsuarioAutenticado usuario;
    private final Clock clock;
    private final Random sorteio = new SecureRandom();

    public TentativaService(SimuladoRepository simulados, SimuladoQuestaoRepository simuladoQuestoes,
            TentativaRepository tentativas, RespostaQuestaoRepository respostas, CorrecaoService correcao,
            MontadorTentativa montador, UsuarioAutenticado usuario, Clock clock) {
        this.simulados = simulados;
        this.simuladoQuestoes = simuladoQuestoes;
        this.tentativas = tentativas;
        this.respostas = respostas;
        this.correcao = correcao;
        this.montador = montador;
        this.usuario = usuario;
        this.clock = clock;
    }

    @Transactional
    public InicioTentativa iniciar(Long idSimulado) {
        Long idUsuario = usuario.id();
        tentativas.bloquearUsuario(idUsuario)
                .orElseThrow(() -> new NaoAutenticadoException("Usuário autenticado não encontrado."));
        Instant agora = clock.instant();
        Simulado simulado = simulados.findById(idSimulado)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Simulado", idSimulado));
        simulado.exigirDisponivelEm(agora);

        Optional<Tentativa> emAndamento = tentativas.findFirstBySimuladoIdAndIdUsuarioAndStatusOrderByInicioDesc(
                idSimulado, idUsuario, StatusTentativa.EM_ANDAMENTO);
        if (emAndamento.isPresent()) {
            Tentativa existente = emAndamento.get();
            if (!existente.tempoEsgotadoEm(agora)) {
                return new InicioTentativa(false, montador.montar(existente, false));
            }
            correcao.finalizarBloqueada(existente, agora);
        }

        Integer limite = simulado.getTentativasPermitidas();
        if (limite != null
                && tentativas.countBySimuladoIdAndIdUsuarioAndStatusIn(idSimulado, idUsuario, CONTAM_NO_LIMITE) >= limite) {
            throw new RegraNegocioException("Limite de " + limite + " tentativa(s) para este simulado atingido.");
        }

        List<SimuladoQuestao> selecionadas = selecionar(simulado);
        Tentativa tentativa = tentativas.save(new Tentativa(simulado, idUsuario, agora));
        List<RespostaQuestao> novas = new ArrayList<>(selecionadas.size());
        for (int i = 0; i < selecionadas.size(); i++) {
            SimuladoQuestao sq = selecionadas.get(i);
            novas.add(new RespostaQuestao(tentativa, sq.getQuestao(), i + 1, sq.getPontos()));
        }
        respostas.saveAll(novas);
        tentativas.flush();
        return new InicioTentativa(true, montador.montar(tentativa, false));
    }

    @Transactional
    public TentativaResponse obter(Long idTentativa) {
        Tentativa tentativa = tentativas.bloquear(idTentativa)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tentativa", idTentativa));
        boolean dono = tentativa.getIdUsuario().equals(usuario.id());
        if (!dono && !usuario.ehEquipePedagogica()) {
            throw new AcessoNegadoException("A tentativa pertence a outro usuário.");
        }
        if (tentativa.emAndamento() && tentativa.tempoEsgotadoEm(clock.instant())) {
            correcao.finalizarBloqueada(tentativa, clock.instant());
        }
        return montador.montar(tentativa, correcao.gabaritoLiberado(tentativa));
    }

    @Transactional(readOnly = true)
    public PaginaResponse<TentativaResumoResponse> historico(Long idSimulado, Pageable pageable) {
        Long idUsuario = usuario.id();
        var pagina = idSimulado == null
                ? tentativas.findByIdUsuario(idUsuario, pageable)
                : tentativas.findByIdUsuarioAndSimuladoId(idUsuario, idSimulado, pageable);
        return PaginaResponse.de(pagina, SimuladoMapper::paraResumo);
    }

    private List<SimuladoQuestao> selecionar(Simulado simulado) {
        List<SimuladoQuestao> disponiveis = new ArrayList<>(
                simuladoQuestoes.listarPorStatusDaQuestao(simulado.getId(), StatusQuestao.PUBLICADA));
        if (disponiveis.isEmpty()) {
            throw new RegraNegocioException("O simulado não possui questões publicadas disponíveis.");
        }
        if (simulado.getSelecao() == TipoSelecao.MANUAL) {
            return disponiveis;
        }
        int quantidade = simulado.getQuestoesSortear();
        if (disponiveis.size() < quantidade) {
            throw new RegraNegocioException("Não há questões publicadas suficientes para o sorteio.");
        }
        Collections.shuffle(disponiveis, sorteio);
        return disponiveis.subList(0, quantidade);
    }
}
