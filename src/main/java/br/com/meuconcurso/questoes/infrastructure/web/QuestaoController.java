package br.com.meuconcurso.questoes.infrastructure.web;

import java.util.List;

import org.springframework.data.domain.PageRequest;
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

import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.AlternativaRequest;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.AlternativaResponse;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.AnaliseIaRequest;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.EstatisticaQuestaoResponse;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoFiltro;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoRequest;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoResponse;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoResumoResponse;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.ReordenarAlternativasRequest;
import br.com.meuconcurso.questoes.application.usecase.AlternativaService;
import br.com.meuconcurso.questoes.application.usecase.AnaliseIaQuestaoService;
import br.com.meuconcurso.questoes.application.usecase.EstatisticaQuestaoService;
import br.com.meuconcurso.questoes.application.usecase.QuestaoService;
import br.com.meuconcurso.questoes.domain.model.StatusQuestao;
import br.com.meuconcurso.shared.application.dto.PaginaResponse;
import br.com.meuconcurso.shared.infrastructure.security.UsuarioAutenticado;
import jakarta.validation.Valid;

@RestController
@RequestMapping("${app.api.base-path}/questoes")
public class QuestaoController {

    private final QuestaoService questoes;
    private final AlternativaService alternativas;
    private final EstatisticaQuestaoService estatisticas;
    private final AnaliseIaQuestaoService analiseIa;
    private final UsuarioAutenticado usuario;

    public QuestaoController(QuestaoService questoes, AlternativaService alternativas,
            EstatisticaQuestaoService estatisticas, AnaliseIaQuestaoService analiseIa, UsuarioAutenticado usuario) {
        this.questoes = questoes;
        this.alternativas = alternativas;
        this.estatisticas = estatisticas;
        this.analiseIa = analiseIa;
        this.usuario = usuario;
    }

    @GetMapping
    PaginaResponse<QuestaoResumoResponse> listar(QuestaoFiltro filtro,
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        QuestaoFiltro efetivo = usuario.ehEquipePedagogica() ? filtro : filtro.comStatus(StatusQuestao.PUBLICADA);
        return questoes.listar(efetivo, pageable);
    }

    @GetMapping("/{id}")
    Object buscar(@PathVariable Long id) {
        return usuario.ehEquipePedagogica() ? questoes.buscar(id) : questoes.buscarPublicada(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    QuestaoResponse criar(@Valid @RequestBody QuestaoRequest request) {
        return questoes.criar(request);
    }

    @PutMapping("/{id}")
    QuestaoResponse atualizar(@PathVariable Long id, @Valid @RequestBody QuestaoRequest request) {
        return questoes.atualizar(id, request);
    }

    @PostMapping("/{id}/publicar")
    QuestaoResponse publicar(@PathVariable Long id) {
        return questoes.publicar(id);
    }

    @PostMapping("/{id}/inativar")
    QuestaoResponse inativar(@PathVariable Long id) {
        return questoes.inativar(id);
    }

    @PostMapping("/{id}/anular")
    QuestaoResponse anular(@PathVariable Long id) {
        return questoes.anular(id);
    }

    @PostMapping("/{id}/nova-versao")
    @ResponseStatus(HttpStatus.CREATED)
    QuestaoResponse novaVersao(@PathVariable Long id) {
        return questoes.novaVersao(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable Long id) {
        questoes.excluir(id);
    }

    @GetMapping("/{id}/alternativas")
    Object alternativas(@PathVariable Long id) {
        return usuario.ehEquipePedagogica()
                ? alternativas.listar(id)
                : questoes.buscarPublicada(id).alternativas();
    }

    @PostMapping("/{id}/alternativas")
    @ResponseStatus(HttpStatus.CREATED)
    AlternativaResponse adicionarAlternativa(@PathVariable Long id, @Valid @RequestBody AlternativaRequest request) {
        return alternativas.adicionar(id, request);
    }

    @PutMapping("/{id}/alternativas/{idAlternativa}")
    AlternativaResponse atualizarAlternativa(@PathVariable Long id, @PathVariable Long idAlternativa,
            @Valid @RequestBody AlternativaRequest request) {
        return alternativas.atualizar(id, idAlternativa, request);
    }

    @DeleteMapping("/{id}/alternativas/{idAlternativa}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removerAlternativa(@PathVariable Long id, @PathVariable Long idAlternativa) {
        alternativas.remover(id, idAlternativa);
    }

    @PutMapping("/{id}/alternativas/ordem")
    List<AlternativaResponse> reordenar(@PathVariable Long id,
            @Valid @RequestBody ReordenarAlternativasRequest request) {
        return alternativas.reordenar(id, request.idsNaOrdem());
    }

    @GetMapping("/{id}/estatisticas")
    EstatisticaQuestaoResponse estatisticas(@PathVariable Long id) {
        return estatisticas.buscar(id);
    }

    @GetMapping("/estatisticas")
    PaginaResponse<EstatisticaQuestaoResponse> listarEstatisticas(@RequestParam(required = false) Long idConcurso,
            Pageable pageable) {
        return estatisticas.listar(idConcurso, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
    }

    @PostMapping("/{id}/analise-ia")
    QuestaoResponse analisarComIa(@PathVariable Long id, @RequestBody(required = false) AnaliseIaRequest request) {
        return analiseIa.analisar(id, request == null ? null : request.modelo());
    }
}
