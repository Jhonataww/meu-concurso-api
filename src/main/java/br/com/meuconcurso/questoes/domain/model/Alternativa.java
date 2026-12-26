package br.com.meuconcurso.questoes.domain.model;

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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "tab_alternativa")
public class Alternativa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_alternativa")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_questao", nullable = false, updatable = false)
    private Questao questao;

    @Column(name = "cd_alternativa", nullable = false, length = 10)
    private String codigo;

    @Column(name = "nr_ordem", nullable = false)
    private Integer ordem;

    @Column(name = "ds_alternativa", nullable = false, columnDefinition = "text")
    private String texto;

    @Column(name = "fl_correta", nullable = false)
    private Boolean correta = Boolean.FALSE;

    @Column(name = "ds_justificativa", columnDefinition = "text")
    private String justificativa;

    @Column(name = "dt_inclusao", nullable = false, updatable = false)
    private Instant dataInclusao;

    @Column(name = "dt_atualizacao")
    private Instant dataAtualizacao;

    @Column(name = "id_usuario_inclusao", updatable = false)
    private Long idUsuarioInclusao;

    @Column(name = "id_usuario_atualizacao")
    private Long idUsuarioAtualizacao;

    protected Alternativa() {
    }

    public Alternativa(Questao questao) {
        this.questao = questao;
    }

    @PrePersist
    void aoIncluir() {
        dataInclusao = Instant.now();
    }

    @PreUpdate
    void aoAtualizar() {
        dataAtualizacao = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Questao getQuestao() {
        return questao;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo == null ? null : codigo.trim();
    }

    public Integer getOrdem() {
        return ordem;
    }

    public void setOrdem(Integer ordem) {
        this.ordem = ordem;
    }

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }

    public boolean isCorreta() {
        return Boolean.TRUE.equals(correta);
    }

    public void setCorreta(boolean correta) {
        this.correta = correta;
    }

    public String getJustificativa() {
        return justificativa;
    }

    public void setJustificativa(String justificativa) {
        this.justificativa = justificativa;
    }

    public void setIdUsuarioInclusao(Long idUsuarioInclusao) {
        this.idUsuarioInclusao = idUsuarioInclusao;
    }

    public void setIdUsuarioAtualizacao(Long idUsuarioAtualizacao) {
        this.idUsuarioAtualizacao = idUsuarioAtualizacao;
    }
}
