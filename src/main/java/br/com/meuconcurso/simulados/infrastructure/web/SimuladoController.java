package br.com.meuconcurso.simulados.infrastructure.web;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

import br.com.meuconcurso.shared.application.dto.PaginaResponse;
import br.com.meuconcurso.shared.domain.exception.AcessoNegadoException;
import br.com.meuconcurso.shared.infrastructure.security.UsuarioAutenticado;
import br.com.meuconcurso.simulados.application.dto.SimuladoDtos.AlterarSimuladoQuestaoRequest;
import br.com.meuconcurso.simulados.application.dto.SimuladoDtos.SimuladoQuestaoRequest;
import br.com.meuconcurso.simulados.application.dto.SimuladoDtos.SimuladoQuestaoResponse;
import br.com.meuconcurso.simulados.application.dto.SimuladoDtos.SimuladoRequest;
import br.com.meuconcurso.simulados.application.dto.SimuladoDtos.SimuladoResponse;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.InicioTentativa;
import br.com.meuconcurso.simulados.application.dto.TentativaDtos.TentativaResponse;
import br.com.meuconcurso.simulados.application.usecase.SimuladoService;
import br.com.meuconcurso.simulados.application.usecase.TentativaService;
import br.com.meuconcurso.simulados.domain.model.StatusSimulado;
import jakarta.validation.Valid;

@RestController
@RequestMapping("${app.api.base-path}/simulados")
public class SimuladoController {

    private final SimuladoService simulados;
    private final TentativaService tentativas;
    private final UsuarioAutenticado usuario;

    public SimuladoController(SimuladoService simulados, TentativaService tentativas, UsuarioAutenticado usuario) {
        this.simulados = simulados;
        this.tentativas = tentativas;
        this.usuario = usuario;
    }

    @GetMapping
    PaginaResponse<SimuladoResponse> listar(@RequestParam(required = false) StatusSimulado status,
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return usuario.ehEquipePedagogica()
                ? simulados.listar(status, pageable)
                : simulados.listarDisponiveis(pageable);
    }

    @GetMapping("/{id}")
    SimuladoResponse buscar(@PathVariable Long id) {
        return simulados.buscar(id, !usuario.ehEquipePedagogica());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SimuladoResponse criar(@Valid @RequestBody SimuladoRequest request) {
        return simulados.criar(request);
    }

    @PutMapping("/{id}")
    SimuladoResponse atualizar(@PathVariable Long id, @Valid @RequestBody SimuladoRequest request) {
        return simulados.atualizar(id, request);
    }

    @PostMapping("/{id}/publicar")
    SimuladoResponse publicar(@PathVariable Long id) {
        return simulados.publicar(id);
    }

    @PostMapping("/{id}/encerrar")
    SimuladoResponse encerrar(@PathVariable Long id) {
        return simulados.encerrar(id);
    }

    @PostMapping("/{id}/inativar")
    SimuladoResponse inativar(@PathVariable Long id) {
        return simulados.inativar(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable Long id) {
        simulados.excluir(id);
    }

    @GetMapping("/{id}/questoes")
    List<SimuladoQuestaoResponse> questoes(@PathVariable Long id) {
        if (!usuario.ehEquipePedagogica()) {
            throw new AcessoNegadoException("As questões do simulado são exibidas apenas durante a tentativa.");
        }
        return simulados.listarQuestoes(id);
    }

    @PostMapping("/{id}/questoes")
    @ResponseStatus(HttpStatus.CREATED)
    SimuladoQuestaoResponse adicionarQuestao(@PathVariable Long id,
            @Valid @RequestBody SimuladoQuestaoRequest request) {
        return simulados.adicionarQuestao(id, request);
    }

    @PutMapping("/{id}/questoes/{idQuestao}")
    SimuladoQuestaoResponse alterarQuestao(@PathVariable Long id, @PathVariable Long idQuestao,
            @Valid @RequestBody AlterarSimuladoQuestaoRequest request) {
        return simulados.alterarQuestao(id, idQuestao, request);
    }

    @DeleteMapping("/{id}/questoes/{idQuestao}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removerQuestao(@PathVariable Long id, @PathVariable Long idQuestao) {
        simulados.removerQuestao(id, idQuestao);
    }

    @PostMapping("/{id}/iniciar")
    ResponseEntity<TentativaResponse> iniciar(@PathVariable Long id) {
        InicioTentativa inicio = tentativas.iniciar(id);
        return ResponseEntity.status(inicio.nova() ? HttpStatus.CREATED : HttpStatus.OK).body(inicio.tentativa());
    }
}
