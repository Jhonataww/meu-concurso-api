package br.com.meuconcurso.questoes.application.usecase;

import java.util.function.Consumer;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.meuconcurso.questoes.application.dto.ConcursoDtos.ConcursoFiltro;
import br.com.meuconcurso.questoes.application.dto.ConcursoDtos.ConcursoRequest;
import br.com.meuconcurso.questoes.application.dto.ConcursoDtos.ConcursoResponse;
import br.com.meuconcurso.questoes.application.mapper.QuestaoMapper;
import br.com.meuconcurso.questoes.domain.model.Concurso;
import br.com.meuconcurso.questoes.domain.repository.ConcursoRepository;
import br.com.meuconcurso.questoes.domain.repository.QuestaoRepository;
import br.com.meuconcurso.questoes.infrastructure.persistence.QuestaoSpecifications;
import br.com.meuconcurso.shared.application.dto.PaginaResponse;
import br.com.meuconcurso.shared.domain.exception.ConflitoException;
import br.com.meuconcurso.shared.domain.exception.RecursoNaoEncontradoException;
import br.com.meuconcurso.shared.infrastructure.security.UsuarioAutenticado;

@Service
public class ConcursoService {

    private final ConcursoRepository concursos;
    private final QuestaoRepository questoes;
    private final UsuarioAutenticado usuario;

    public ConcursoService(ConcursoRepository concursos, QuestaoRepository questoes, UsuarioAutenticado usuario) {
        this.concursos = concursos;
        this.questoes = questoes;
        this.usuario = usuario;
    }

    @Transactional
    public ConcursoResponse criar(ConcursoRequest request) {
        String referencia = QuestaoMapper.vazioComoNulo(request.referencia());
        if (referencia != null && concursos.existsByReferenciaIgnoreCase(referencia)) {
            throw new ConflitoException("Já existe um concurso com a referência " + referencia + ".");
        }
        Concurso concurso = new Concurso();
        QuestaoMapper.copiar(request, concurso);
        concurso.setIdUsuarioInclusao(usuario.id());
        return QuestaoMapper.paraResponse(concursos.save(concurso));
    }

    @Transactional
    public ConcursoResponse atualizar(Long id, ConcursoRequest request) {
        Concurso concurso = carregarParaEdicao(id);
        concurso.exigirEditavel();
        String referencia = QuestaoMapper.vazioComoNulo(request.referencia());
        if (referencia != null && concursos.existsByReferenciaIgnoreCaseAndIdNot(referencia, id)) {
            throw new ConflitoException("Já existe um concurso com a referência " + referencia + ".");
        }
        QuestaoMapper.copiar(request, concurso);
        concurso.setIdUsuarioAtualizacao(usuario.id());
        return QuestaoMapper.paraResponse(concursos.saveAndFlush(concurso));
    }

    @Transactional(readOnly = true)
    public ConcursoResponse buscar(Long id) {
        return QuestaoMapper.paraResponse(carregar(id));
    }

    @Transactional(readOnly = true)
    public PaginaResponse<ConcursoResponse> listar(ConcursoFiltro filtro, Pageable pageable) {
        return PaginaResponse.de(concursos.findAll(QuestaoSpecifications.concursos(filtro), pageable),
                QuestaoMapper::paraResponse);
    }

    @Transactional
    public ConcursoResponse publicar(Long id) {
        return alterarStatus(id, Concurso::publicar);
    }

    @Transactional
    public ConcursoResponse encerrar(Long id) {
        return alterarStatus(id, Concurso::encerrar);
    }

    @Transactional
    public ConcursoResponse arquivar(Long id) {
        return alterarStatus(id, Concurso::arquivar);
    }

    @Transactional
    public void excluir(Long id) {
        Concurso concurso = carregarParaEdicao(id);
        if (questoes.existsByConcursoId(id)) {
            throw new ConflitoException("O concurso possui questões vinculadas. Utilize o arquivamento.");
        }
        concursos.delete(concurso);
    }

    private Concurso carregar(Long id) {
        return concursos.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Concurso", id));
    }

    private Concurso carregarParaEdicao(Long id) {
        Concurso concurso = carregar(id);
        usuario.exigirAutoria(concurso.getIdUsuarioInclusao());
        return concurso;
    }

    private ConcursoResponse alterarStatus(Long id, Consumer<Concurso> acao) {
        Concurso concurso = carregarParaEdicao(id);
        acao.accept(concurso);
        concurso.setIdUsuarioAtualizacao(usuario.id());
        return QuestaoMapper.paraResponse(concursos.saveAndFlush(concurso));
    }
}
