package br.com.meuconcurso.simulados.infrastructure.web;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.meuconcurso.shared.application.dto.PaginaResponse;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.CorrecaoManualRequest;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.RespostaRegistradaResponse;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.RespostaRequest;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.TentativaResponse;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.TentativaResumoResponse;
import br.com.meuconcurso.simulados.application.usecase.CorrecaoService;
import br.com.meuconcurso.simulados.application.usecase.RespostaQuestaoService;
import br.com.meuconcurso.simulados.application.usecase.TentativaService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("${app.api.base-path}/tentativas")
public class TentativaController {

    private final TentativaService tentativas;
    private final RespostaQuestaoService respostas;
    private final CorrecaoService correcao;

    public TentativaController(TentativaService tentativas, RespostaQuestaoService respostas,
            CorrecaoService correcao) {
        this.tentativas = tentativas;
        this.respostas = respostas;
        this.correcao = correcao;
    }

    @GetMapping
    PaginaResponse<TentativaResumoResponse> historico(@RequestParam(required = false) Long idSimulado,
            @PageableDefault(size = 20, sort = "inicio", direction = Sort.Direction.DESC) Pageable pageable) {
        return tentativas.historico(idSimulado, pageable);
    }

    @GetMapping("/pendentes-correcao")
    PaginaResponse<TentativaResumoResponse> pendentesCorrecao(
            @PageableDefault(size = 20, sort = "finalizacao") Pageable pageable) {
        return correcao.pendentes(pageable);
    }

    @GetMapping("/{id}")
    TentativaResponse obter(@PathVariable Long id) {
        return tentativas.obter(id);
    }

    @PostMapping("/{id}/respostas")
    RespostaRegistradaResponse responder(@PathVariable Long id, @Valid @RequestBody RespostaRequest request) {
        return respostas.registrar(id, request);
    }

    @PostMapping("/{id}/finalizar")
    TentativaResponse finalizar(@PathVariable Long id) {
        return correcao.finalizar(id);
    }

    @PutMapping("/{id}/respostas/{idResposta}/correcao")
    TentativaResponse corrigir(@PathVariable Long id, @PathVariable Long idResposta,
            @Valid @RequestBody CorrecaoManualRequest request) {
        return correcao.corrigirManual(id, idResposta, request);
    }
}
