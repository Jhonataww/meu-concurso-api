package br.com.meuconcurso.identidade.domain.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "tab_token_redefinicao_senha")
public class TokenRedefinicaoSenha {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_token")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(name = "ds_token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "dt_expiracao", nullable = false)
    private Instant expiracao;

    @Column(name = "dt_utilizacao")
    private Instant utilizacao;

    @Column(name = "dt_inclusao", nullable = false, updatable = false)
    private Instant dataInclusao;

    protected TokenRedefinicaoSenha() {
    }

    public TokenRedefinicaoSenha(Usuario usuario, String tokenHash, Instant expiracao) {
        this.usuario = usuario;
        this.tokenHash = tokenHash;
        this.expiracao = expiracao;
    }

    @PrePersist
    void aoIncluir() {
        dataInclusao = Instant.now();
    }

    public boolean validoEm(Instant agora) {
        return utilizacao == null && expiracao.isAfter(agora);
    }

    public void utilizar(Instant agora) {
        utilizacao = agora;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public Instant getExpiracao() {
        return expiracao;
    }
}
