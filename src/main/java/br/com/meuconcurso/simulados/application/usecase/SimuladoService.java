package br.com.meuconcurso.simulados.application.usecase;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Objects;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.meuconcurso.questoes.domain.model.Questao;
import br.com.meuconcurso.questoes.domain.model.StatusQuestao;
import br.com.meuconcurso.questoes.domain.repository.QuestaoRepository;
import br.com.meuconcurso.shared.application.dto.PaginaResponse;
import br.com.meuconcurso.shared.domain.exception.ConflitoException;
import br.com.meuconcurso.shared.domain.exception.RecursoNaoEncontradoException;
import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;
import br.com.meuconcurso.shared.infrastructure.security.UsuarioAutenticado;
import br.com.meuconcurso.simulados.application.dto.SimuladoDtos.AlterarSimuladoQuestaoRequest;
import br.com.meuconcurso.simulados.application.dto.SimuladoDtos.SimuladoQuestaoRequest;
import br.com.meuconcurso.simulados.application.dto.SimuladoDtos.SimuladoQuestaoResponse;
import br.com.meuconcurso.simulados.application.dto.SimuladoDtos.SimuladoRequest;
import br.com.meuconcurso.simulados.application.dto.SimuladoDtos.SimuladoResponse;
import br.com.meuconcurso.simulados.application.mapper.SimuladoMapper;
import br.com.meuconcurso.simulados.domain.model.Simulado;
import br.com.meuconcurso.simulados.domain.model.SimuladoQuestao;
import br.com.meuconcurso.simulados.domain.model.StatusSimulado;
import br.com.meuconcurso.simulados.domain.model.TipoSelecao;
import br.com.meuconcurso.simulados.domain.repository.SimuladoQuestaoRepository;
import br.com.meuconcurso.simulados.domain.repository.SimuladoRepository;
import br.com.meuconcurso.simulados.domain.repository.TentativaRepository;

@Service
public class SimuladoService {

    private final SimuladoRepository simulados;
    private final SimuladoQuestaoRepository simuladoQuestoes;
    private final QuestaoRepository questoes;
    private final TentativaRepository tentativas;
    private final UsuarioAutenticado usuario;
    private final Clock clock;

    public SimuladoService(SimuladoRepository simulados, SimuladoQuestaoRepository simuladoQuestoes,
            QuestaoRepository questoes, TentativaRepository tentativas, UsuarioAutenticado usuario, Clock clock) {
        this.simulados = simulados;
        this.simuladoQuestoes = simuladoQuestoes;
        this.questoes = questoes;
        this.tentativas = tentativas;
        this.usuario = usuario;
        this.clock = clock;
    }

    @Transactional
    public SimuladoResponse criar(SimuladoRequest request) {
        Simulado simulado = new Simulado();
        SimuladoMapper.copiar(request, simulado);
        simulado.validarConfiguracao();
        simulado.setIdUsuarioCriacao(usuario.id());
        return SimuladoMapper.paraResponse(simulados.save(simulado));
    }

    @Transactional
    public SimuladoResponse atualizar(Long id, SimuladoRequest request) {
        Simulado simulado = carregarParaEdicao(id);
        if (simulado.getStatus() == StatusSimulado.RASCUNHO) {
            SimuladoMapper.copiar(request, simulado);
        } else if (simulado.getStatus() == StatusSimulado.PUBLICADO) {
            if (request.selecao() != simulado.getSelecao()
                    || !Objects.equals(request.questoesSortear(), simulado.getQuestoesSortear())
                    || !Objects.equals(request.tempoLimiteMinutos(), simulado.getTempoLimiteMinutos())
                    || !Objects.equals(request.tentativasPermitidas(), simulado.getTentativasPermitidas())) {
                throw new RegraNegocioException(
                        "Simulado publicado só permite alterar nome, descrição, exibição do gabarito e período de disponibilidade.");
            }
            simulado.setNome(request.nome().trim());
            simulado.setDescricao(request.descricao());
            simulado.setExibirGabarito(Boolean.TRUE.equals(request.exibirGabarito()));
            simulado.setDisponivelInicio(request.disponivelInicio());
            simulado.setDisponivelFim(request.disponivelFim());
        } else {
            throw new RegraNegocioException("Simulado encerrado ou inativo não pode ser alterado.");
        }
        simulado.validarConfiguracao();
        return SimuladoMapper.paraResponse(simulados.saveAndFlush(simulado));
    }

    @Transactional(readOnly = true)
    public SimuladoResponse buscar(Long id, boolean somentePublicado) {
        Simulado simulado = carregar(id);
        if (somentePublicado && simulado.getStatus() != StatusSimulado.PUBLICADO) {
            throw new RecursoNaoEncontradoException("Simulado", id);
        }
        return SimuladoMapper.paraResponse(simulado);
    }

    @Transactional(readOnly = true)
    public PaginaResponse<SimuladoResponse> listar(StatusSimulado status, Pageable pageable) {
        var pagina = status == null ? simulados.findAll(pageable) : simulados.findByStatus(status, pageable);
        return PaginaResponse.de(pagina, SimuladoMapper::paraResponse);
    }

    @Transactional(readOnly = true)
    public PaginaResponse<SimuladoResponse> listarDisponiveis(Pageable pageable) {
        return PaginaResponse.de(simulados.listarDisponiveis(clock.instant(), pageable), SimuladoMapper::paraResponse);
    }

    @Transactional
    public SimuladoResponse publicar(Long id) {
        Simulado simulado = carregarParaEdicao(id);
        simulado.validarConfiguracao();
        List<SimuladoQuestao> vinculadas = simuladoQuestoes.listarComQuestao(id);
        if (vinculadas.isEmpty()) {
            throw new RegraNegocioException("O simulado não possui questões.");
        }
        long publicadas = vinculadas.stream()
                .filter(sq -> sq.getQuestao().getStatus() == StatusQuestao.PUBLICADA)
                .count();
        if (simulado.getSelecao() == TipoSelecao.MANUAL && publicadas != vinculadas.size()) {
            throw new RegraNegocioException("Todas as questões de um simulado manual devem estar publicadas.");
        }
        if (simulado.getSelecao() == TipoSelecao.ALEATORIA && publicadas < simulado.getQuestoesSortear()) {
            throw new RegraNegocioException("O conjunto possui " + publicadas
                    + " questões publicadas, menos que as " + simulado.getQuestoesSortear() + " a sortear.");
        }
        simulado.publicar();
        return SimuladoMapper.paraResponse(simulados.saveAndFlush(simulado));
    }

    @Transactional
    public SimuladoResponse encerrar(Long id) {
        Simulado simulado = carregarParaEdicao(id);
        simulado.encerrar();
        return SimuladoMapper.paraResponse(simulados.saveAndFlush(simulado));
    }

    @Transactional
    public SimuladoResponse inativar(Long id) {
        Simulado simulado = carregarParaEdicao(id);
        simulado.inativar();
        return SimuladoMapper.paraResponse(simulados.saveAndFlush(simulado));
    }

    @Transactional
    public void excluir(Long id) {
        Simulado simulado = carregarParaEdicao(id);
        if (tentativas.existsBySimuladoId(id)) {
            throw new ConflitoException("O simulado possui tentativas registradas. Utilize a inativação.");
        }
        simuladoQuestoes.deleteBySimuladoId(id);
        simulados.delete(simulado);
    }

    @Transactional(readOnly = true)
    public List<SimuladoQuestaoResponse> listarQuestoes(Long idSimulado) {
        carregar(idSimulado);
        return simuladoQuestoes.listarComQuestao(idSimulado).stream().map(SimuladoMapper::paraResponse).toList();
    }

    @Transactional
    public SimuladoQuestaoResponse adicionarQuestao(Long idSimulado, SimuladoQuestaoRequest request) {
        Simulado simulado = carregarParaEdicao(idSimulado);
        simulado.exigirRascunho();
        Questao questao = questoes.findById(request.idQuestao())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Questão", request.idQuestao()));
        if (questao.getStatus() != StatusQuestao.PUBLICADA) {
            throw new RegraNegocioException("Somente questões publicadas podem ser adicionadas a simulados.");
        }
        if (simuladoQuestoes.existsBySimuladoIdAndQuestaoId(idSimulado, questao.getId())) {
            throw new ConflitoException("A questão já faz parte do simulado.");
        }
        int ordem = request.ordem() == null ? simuladoQuestoes.maiorOrdem(idSimulado) + 1 : request.ordem();
        BigDecimal pontos = request.pontos() == null ? questao.getPontuacao() : request.pontos();
        SimuladoQuestao vinculo = simuladoQuestoes.saveAndFlush(new SimuladoQuestao(simulado, questao, ordem, pontos));
        return SimuladoMapper.paraResponse(vinculo);
    }

    @Transactional
    public SimuladoQuestaoResponse alterarQuestao(Long idSimulado, Long idQuestao,
            AlterarSimuladoQuestaoRequest request) {
        carregarParaEdicao(idSimulado).exigirRascunho();
        SimuladoQuestao vinculo = carregarVinculo(idSimulado, idQuestao);
        if (request.ordem() != null) {
            vinculo.setOrdem(request.ordem());
        }
        if (request.pontos() != null) {
            vinculo.setPontos(request.pontos());
        }
        return SimuladoMapper.paraResponse(simuladoQuestoes.saveAndFlush(vinculo));
    }

    @Transactional
    public void removerQuestao(Long idSimulado, Long idQuestao) {
        carregarParaEdicao(idSimulado).exigirRascunho();
        simuladoQuestoes.delete(carregarVinculo(idSimulado, idQuestao));
    }

    private SimuladoQuestao carregarVinculo(Long idSimulado, Long idQuestao) {
        return simuladoQuestoes.findBySimuladoIdAndQuestaoId(idSimulado, idQuestao)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Questão do simulado", idQuestao));
    }

    private Simulado carregar(Long id) {
        return simulados.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Simulado", id));
    }

    private Simulado carregarParaEdicao(Long id) {
        Simulado simulado = carregar(id);
        usuario.exigirAutoria(simulado.getIdUsuarioCriacao());
        return simulado;
    }
}
