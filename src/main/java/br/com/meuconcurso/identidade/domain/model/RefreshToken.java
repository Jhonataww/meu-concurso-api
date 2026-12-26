package br.com.meuconcurso.identidade.domain.model;

import java.time.Instant;
import java.util.UUID;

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
@Table(name = "tab_refresh_token")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_refresh_token")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(name = "ds_token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "id_familia", nullable = false)
    private UUID familia;

    @Column(name = "dt_expiracao", nullable = false)
    private Instant expiracao;

    @Column(name = "dt_revogacao")
    private Instant revogacao;

    @Column(name = "dt_inclusao", nullable = false, updatable = false)
    private Instant dataInclusao;

    protected RefreshToken() {
    }

    public RefreshToken(Usuario usuario, String tokenHash, UUID familia, Instant expiracao) {
        this.usuario = usuario;
        this.tokenHash = tokenHash;
        this.familia = familia;
        this.expiracao = expiracao;
    }

    @PrePersist
    void aoIncluir() {
        dataInclusao = Instant.now();
    }

    public boolean revogado() {
        return revogacao != null;
    }

    public boolean expiradoEm(Instant agora) {
        return !expiracao.isAfter(agora);
    }

    public void revogar(Instant agora) {
        if (revogacao == null) {
            revogacao = agora;
        }
    }

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public UUID getFamilia() {
        return familia;
    }

    public Instant getExpiracao() {
        return expiracao;
    }
}
