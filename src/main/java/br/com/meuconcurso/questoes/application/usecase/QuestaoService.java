package br.com.meuconcurso.questoes.application.usecase;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.AlternativaRequest;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoFiltro;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoPublicaResponse;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoRequest;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoResponse;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoResumoResponse;
import br.com.meuconcurso.questoes.application.mapper.QuestaoMapper;
import br.com.meuconcurso.questoes.domain.model.Alternativa;
import br.com.meuconcurso.questoes.domain.model.Concurso;
import br.com.meuconcurso.questoes.domain.model.DificuldadeQuestao;
import br.com.meuconcurso.questoes.domain.model.OrigemQuestao;
import br.com.meuconcurso.questoes.domain.model.Questao;
import br.com.meuconcurso.questoes.domain.model.StatusQuestao;
import br.com.meuconcurso.questoes.domain.repository.AlternativaRepository;
import br.com.meuconcurso.questoes.domain.repository.ConcursoRepository;
import br.com.meuconcurso.questoes.domain.repository.QuestaoRepository;
import br.com.meuconcurso.questoes.domain.service.ValidadorQuestao;
import br.com.meuconcurso.questoes.infrastructure.persistence.QuestaoSpecifications;
import br.com.meuconcurso.shared.application.dto.PaginaResponse;
import br.com.meuconcurso.shared.domain.exception.ConflitoException;
import br.com.meuconcurso.shared.domain.exception.RecursoNaoEncontradoException;
import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;
import br.com.meuconcurso.shared.infrastructure.security.UsuarioAutenticado;

@Service
public class QuestaoService {

    private final QuestaoRepository questoes;
    private final ConcursoRepository concursos;
    private final AlternativaRepository alternativas;
    private final PoliticaVersionamentoQuestao politica;
    private final UsuarioAutenticado usuario;

    public QuestaoService(QuestaoRepository questoes, ConcursoRepository concursos,
            AlternativaRepository alternativas, PoliticaVersionamentoQuestao politica, UsuarioAutenticado usuario) {
        this.questoes = questoes;
        this.concursos = concursos;
        this.alternativas = alternativas;
        this.politica = politica;
        this.usuario = usuario;
    }

    @Transactional
    public QuestaoResponse criar(QuestaoRequest request) {
        ValidadorQuestao.validarTipoCorrecao(request.tipo(), request.tipoCorrecao());
        Questao questao = new Questao();
        aplicarEstrutura(questao, request);
        aplicarMetadados(questao, request);
        questao.setIdUsuarioInclusao(usuario.id());
        questoes.save(questao);
        List<AlternativaRequest> novas = request.alternativas() == null ? List.of() : request.alternativas();
        for (int i = 0; i < novas.size(); i++) {
            Alternativa alternativa = new Alternativa(questao);
            QuestaoMapper.copiar(novas.get(i), alternativa, i + 1);
            alternativa.setIdUsuarioInclusao(usuario.id());
            alternativas.save(alternativa);
        }
        return detalhar(questao);
    }

    @Transactional
    public QuestaoResponse atualizar(Long id, QuestaoRequest request) {
        Questao questao = carregarParaEdicao(id);
        ValidadorQuestao.validarTipoCorrecao(request.tipo(), request.tipoCorrecao());
        if (alteraEstrutura(questao, request)) {
            politica.exigirEstruturaEditavel(questao);
            aplicarEstrutura(questao, request);
        }
        aplicarMetadados(questao, request);
        questao.setIdUsuarioAtualizacao(usuario.id());
        politica.revalidarSePublicada(questao);
        questoes.saveAndFlush(questao);
        return detalhar(questao);
    }

    @Transactional(readOnly = true)
    public QuestaoResponse buscar(Long id) {
        return detalhar(carregar(id));
    }

    @Transactional(readOnly = true)
    public QuestaoPublicaResponse buscarPublicada(Long id) {
        Questao questao = carregar(id);
        if (questao.getStatus() != StatusQuestao.PUBLICADA) {
            throw new RecursoNaoEncontradoException("Questão", id);
        }
        return QuestaoMapper.paraPublica(questao, alternativas.findByQuestaoIdOrderByOrdemAsc(id));
    }

    @Transactional(readOnly = true)
    public PaginaResponse<QuestaoResumoResponse> listar(QuestaoFiltro filtro, Pageable pageable) {
        return PaginaResponse.de(questoes.findAll(QuestaoSpecifications.questoes(filtro), pageable),
                QuestaoMapper::paraResumo);
    }

    @Transactional(readOnly = true)
    public PaginaResponse<QuestaoResumoResponse> listarDoConcurso(Long idConcurso, StatusQuestao status,
            Pageable pageable) {
        if (!concursos.existsById(idConcurso)) {
            throw new RecursoNaoEncontradoException("Concurso", idConcurso);
        }
        var pagina = status == null
                ? questoes.findByConcursoId(idConcurso, pageable)
                : questoes.findByConcursoIdAndStatus(idConcurso, status, pageable);
        return PaginaResponse.de(pagina, QuestaoMapper::paraResumo);
    }

    @Transactional
    public QuestaoResponse publicar(Long id) {
        Questao questao = carregarParaEdicao(id);
        politica.validarParaPublicacao(questao);
        return alterarStatus(questao, Questao::marcarPublicada);
    }

    @Transactional
    public QuestaoResponse inativar(Long id) {
        return alterarStatus(carregarParaEdicao(id), Questao::inativar);
    }

    @Transactional
    public QuestaoResponse anular(Long id) {
        return alterarStatus(carregarParaEdicao(id), Questao::anular);
    }

    @Transactional
    public QuestaoResponse novaVersao(Long id) {
        Questao original = carregar(id);
        if (original.getOrigem() == OrigemQuestao.PROVA_OFICIAL) {
            throw new RegraNegocioException(
                    "Questões de prova oficial mantêm o número da prova. Para corrigir o gabarito, anule a questão.");
        }
        Questao copia = new Questao();
        copia.setConcurso(original.getConcurso());
        copia.setOrigem(original.getOrigem());
        copia.setCaderno(original.getCaderno());
        copia.setNumero(original.getConcurso() == null ? original.getNumero() : null);
        copia.setCodigoOrigem(original.getCodigoOrigem());
        copia.setTipo(original.getTipo());
        copia.setTipoCorrecao(original.getTipoCorrecao());
        copia.setEnunciado(original.getEnunciado());
        copia.setTextoBase(original.getTextoBase());
        copia.setDisciplina(original.getDisciplina());
        copia.setAssunto(original.getAssunto());
        copia.setDificuldade(original.getDificuldade());
        copia.setPontuacao(original.getPontuacao());
        copia.setResolucao(original.getResolucao());
        copia.setAnaliseProfessor(original.getAnaliseProfessor());
        copia.setFonte(original.getFonte());
        copia.setUrlFonte(original.getUrlFonte());
        copia.setIdUsuarioInclusao(usuario.id());
        questoes.save(copia);
        for (Alternativa a : alternativas.findByQuestaoIdOrderByOrdemAsc(id)) {
            Alternativa nova = new Alternativa(copia);
            nova.setCodigo(a.getCodigo());
            nova.setOrdem(a.getOrdem());
            nova.setTexto(a.getTexto());
            nova.setCorreta(a.isCorreta());
            nova.setJustificativa(a.getJustificativa());
            nova.setIdUsuarioInclusao(usuario.id());
            alternativas.save(nova);
        }
        return detalhar(copia);
    }

    @Transactional
    public void excluir(Long id) {
        Questao questao = carregarParaEdicao(id);
        if (questao.getStatus() != StatusQuestao.RASCUNHO || questoes.vinculadaASimulado(id)
                || questoes.possuiHistorico(id)) {
            throw new ConflitoException(
                    "Somente questões em rascunho e sem vínculo com simulados podem ser excluídas. Utilize a inativação.");
        }
        alternativas.deleteAll(alternativas.findByQuestaoIdOrderByOrdemAsc(id));
        questoes.delete(questao);
    }

    private Questao carregar(Long id) {
        return questoes.findWithConcursoById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Questão", id));
    }

    private Questao carregarParaEdicao(Long id) {
        Questao questao = carregar(id);
        usuario.exigirAutoria(questao.getIdUsuarioInclusao());
        return questao;
    }

    private QuestaoResponse detalhar(Questao questao) {
        return QuestaoMapper.paraResponse(questao, alternativas.findByQuestaoIdOrderByOrdemAsc(questao.getId()));
    }

    private QuestaoResponse alterarStatus(Questao questao, Consumer<Questao> acao) {
        acao.accept(questao);
        questao.setIdUsuarioAtualizacao(usuario.id());
        questoes.saveAndFlush(questao);
        return detalhar(questao);
    }

    private boolean alteraEstrutura(Questao q, QuestaoRequest r) {
        Long idConcursoAtual = q.getConcurso() == null ? null : q.getConcurso().getId();
        String caderno = r.caderno() == null || r.caderno().isBlank() ? Questao.CADERNO_PADRAO : r.caderno().trim();
        BigDecimal pontuacao = r.pontuacao() == null ? q.getPontuacao() : r.pontuacao();
        return !Objects.equals(idConcursoAtual, r.idConcurso())
                || q.getOrigem() != r.origem()
                || !Objects.equals(q.getCaderno(), caderno)
                || !Objects.equals(q.getNumero(), r.numero())
                || q.getTipo() != r.tipo()
                || q.getTipoCorrecao() != r.tipoCorrecao()
                || !Objects.equals(q.getEnunciado(), r.enunciado())
                || !Objects.equals(q.getTextoBase(), r.textoBase())
                || q.getPontuacao().compareTo(pontuacao) != 0;
    }

    private void aplicarEstrutura(Questao q, QuestaoRequest r) {
        q.setConcurso(r.idConcurso() == null ? null : buscarConcursoEditavel(r.idConcurso()));
        if (r.origem() == OrigemQuestao.PROVA_OFICIAL && (r.idConcurso() == null || r.numero() == null)) {
            throw new RegraNegocioException("Questão de prova oficial exige concurso e número da questão.");
        }
        q.setOrigem(r.origem());
        q.setCaderno(r.caderno());
        q.setNumero(r.numero());
        q.setTipo(r.tipo());
        q.setTipoCorrecao(r.tipoCorrecao());
        q.setEnunciado(r.enunciado());
        q.setTextoBase(r.textoBase());
        if (r.pontuacao() != null) {
            q.setPontuacao(r.pontuacao());
        }
    }

    private void aplicarMetadados(Questao q, QuestaoRequest r) {
        q.setCodigoOrigem(QuestaoMapper.vazioComoNulo(r.codigoOrigem()));
        q.setDisciplina(QuestaoMapper.vazioComoNulo(r.disciplina()));
        q.setAssunto(QuestaoMapper.vazioComoNulo(r.assunto()));
        q.setDificuldade(r.dificuldade() == null ? DificuldadeQuestao.NAO_CLASSIFICADA : r.dificuldade());
        q.setResolucao(r.resolucao());
        q.setAnaliseProfessor(r.analiseProfessor());
        q.setFonte(QuestaoMapper.vazioComoNulo(r.fonte()));
        q.setUrlFonte(QuestaoMapper.vazioComoNulo(r.urlFonte()));
    }

    private Concurso buscarConcursoEditavel(Long idConcurso) {
        Concurso concurso = concursos.findById(idConcurso)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Concurso", idConcurso));
        concurso.exigirEditavel();
        return concurso;
    }
}
