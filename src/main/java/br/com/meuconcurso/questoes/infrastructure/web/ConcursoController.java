package br.com.meuconcurso.questoes.infrastructure.web;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.meuconcurso.questoes.application.dto.ConcursoDtos.ConcursoFiltro;
import br.com.meuconcurso.questoes.application.dto.ConcursoDtos.ConcursoRequest;
import br.com.meuconcurso.questoes.application.dto.ConcursoDtos.ConcursoResponse;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoResumoResponse;
import br.com.meuconcurso.questoes.application.usecase.ConcursoService;
import br.com.meuconcurso.questoes.application.usecase.QuestaoService;
import br.com.meuconcurso.questoes.domain.model.StatusQuestao;
import br.com.meuconcurso.shared.application.dto.PaginaResponse;
import br.com.meuconcurso.shared.infrastructure.security.UsuarioAutenticado;
import jakarta.validation.Valid;

@RestController
@RequestMapping("${app.api.base-path}/concursos")
public class ConcursoController {

    private final ConcursoService concursos;
    private final QuestaoService questoes;
    private final UsuarioAutenticado usuario;

    public ConcursoController(ConcursoService concursos, QuestaoService questoes, UsuarioAutenticado usuario) {
        this.concursos = concursos;
        this.questoes = questoes;
        this.usuario = usuario;
    }

    @GetMapping
    PaginaResponse<ConcursoResponse> listar(ConcursoFiltro filtro,
            @PageableDefault(size = 20, sort = "anoProva") Pageable pageable) {
        return concursos.listar(filtro, pageable);
    }

    @GetMapping("/{id}")
    ConcursoResponse buscar(@PathVariable Long id) {
        return concursos.buscar(id);
    }

    @GetMapping("/{id}/questoes")
    PaginaResponse<QuestaoResumoResponse> questoes(@PathVariable Long id,
            @RequestParam(required = false) StatusQuestao status,
            @PageableDefault(size = 50, sort = {"caderno", "numero"}) Pageable pageable) {
        StatusQuestao filtro = usuario.ehEquipePedagogica() ? status : StatusQuestao.PUBLICADA;
        return questoes.listarDoConcurso(id, filtro, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ConcursoResponse criar(@Valid @RequestBody ConcursoRequest request) {
        return concursos.criar(request);
    }

    @PutMapping("/{id}")
    ConcursoResponse atualizar(@PathVariable Long id, @Valid @RequestBody ConcursoRequest request) {
        return concursos.atualizar(id, request);
    }

    @PostMapping("/{id}/publicar")
    ConcursoResponse publicar(@PathVariable Long id) {
        return concursos.publicar(id);
    }

    @PostMapping("/{id}/encerrar")
    ConcursoResponse encerrar(@PathVariable Long id) {
        return concursos.encerrar(id);
    }

    @PostMapping("/{id}/arquivar")
    ConcursoResponse arquivar(@PathVariable Long id) {
        return concursos.arquivar(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable Long id) {
        concursos.excluir(id);
    }
}
