package br.com.meuconcurso.identidade.infrastructure.web;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.meuconcurso.identidade.application.dto.UsuarioDtos.AlterarStatusRequest;
import br.com.meuconcurso.identidade.application.dto.UsuarioDtos.CriarUsuarioRequest;
import br.com.meuconcurso.identidade.application.dto.UsuarioDtos.UsuarioResponse;
import br.com.meuconcurso.identidade.application.usecase.UsuarioService;
import br.com.meuconcurso.shared.application.dto.PaginaResponse;
import br.com.meuconcurso.shared.infrastructure.security.UsuarioAutenticado;
import jakarta.validation.Valid;

@RestController
@RequestMapping("${app.api.base-path}/usuarios")
public class UsuarioController {

    private final UsuarioService usuarios;
    private final UsuarioAutenticado usuarioAutenticado;

    public UsuarioController(UsuarioService usuarios, UsuarioAutenticado usuarioAutenticado) {
        this.usuarios = usuarios;
        this.usuarioAutenticado = usuarioAutenticado;
    }

    @GetMapping("/me")
    UsuarioResponse eu() {
        return usuarios.buscar(usuarioAutenticado.id());
    }

    @GetMapping
    PaginaResponse<UsuarioResponse> listar(@PageableDefault(size = 20, sort = "nome") Pageable pageable) {
        return usuarios.listar(pageable);
    }

    @GetMapping("/{id}")
    UsuarioResponse buscar(@PathVariable Long id) {
        return usuarios.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    UsuarioResponse criar(@Valid @RequestBody CriarUsuarioRequest request) {
        return usuarios.criar(request);
    }

    @PatchMapping("/{id}/status")
    UsuarioResponse alterarStatus(@PathVariable Long id, @Valid @RequestBody AlterarStatusRequest request) {
        return usuarios.alterarStatus(id, request.ativo());
    }
}
