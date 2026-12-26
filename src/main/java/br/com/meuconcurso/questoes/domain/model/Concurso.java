package br.com.meuconcurso.questoes.domain.model;

import java.time.Instant;
import java.time.LocalDate;

import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "tab_concurso")
public class Concurso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_concurso")
    private Long id;

    @Column(name = "cd_referencia", length = 60)
    private String referencia;

    @Enumerated(EnumType.STRING)
    @Column(name = "tp_avaliacao", nullable = false, length = 30)
    private TipoAvaliacao tipo;

    @Column(name = "nm_avaliacao", nullable = false, length = 200)
    private String nome;

    @Column(name = "sg_avaliacao", length = 30)
    private String sigla;

    @Column(name = "nm_orgao", length = 200)
    private String orgao;

    @Column(name = "nm_banca", length = 200)
    private String banca;

    @Column(name = "nr_edital", length = 60)
    private String edital;

    @Column(name = "ano_exercicio")
    private Integer anoExercicio;

    @Column(name = "ano_prova", nullable = false)
    private Integer anoProva;

    @Column(name = "dt_prova")
    private LocalDate dataProva;

    @Column(name = "ds_descricao", columnDefinition = "text")
    private String descricao;

    @Column(name = "url_edital", length = 1000)
    private String urlEdital;

    @Enumerated(EnumType.STRING)
    @Column(name = "st_concurso", nullable = false, length = 20)
    private StatusConcurso status = StatusConcurso.RASCUNHO;

    @Column(name = "dt_inclusao", nullable = false, updatable = false)
    private Instant dataInclusao;

    @Column(name = "dt_atualizacao")
    private Instant dataAtualizacao;

    @Column(name = "id_usuario_inclusao", updatable = false)
    private Long idUsuarioInclusao;

    @Column(name = "id_usuario_atualizacao")
    private Long idUsuarioAtualizacao;

    @Version
    @Column(name = "nr_versao", nullable = false)
    private Integer versao;

    public Concurso() {
    }

    @PrePersist
    void aoIncluir() {
        dataInclusao = Instant.now();
    }

    @PreUpdate
    void aoAtualizar() {
        dataAtualizacao = Instant.now();
    }

    public void publicar() {
        exigirStatus(StatusConcurso.RASCUNHO, "publicar");
        status = StatusConcurso.PUBLICADO;
    }

    public void encerrar() {
        exigirStatus(StatusConcurso.PUBLICADO, "encerrar");
        status = StatusConcurso.ENCERRADO;
    }

    public void arquivar() {
        if (status == StatusConcurso.ARQUIVADO) {
            throw new RegraNegocioException("O concurso já está arquivado.");
        }
        status = StatusConcurso.ARQUIVADO;
    }

    public void exigirEditavel() {
        if (status == StatusConcurso.ARQUIVADO) {
            throw new RegraNegocioException("Concurso arquivado não pode ser alterado.");
        }
    }

    private void exigirStatus(StatusConcurso esperado, String acao) {
        if (status != esperado) {
            throw new RegraNegocioException(
                    "Não é possível " + acao + " um concurso com status " + status + ".");
        }
    }

    public Long getId() {
        return id;
    }

    public String getReferencia() {
        return referencia;
    }

    public void setReferencia(String referencia) {
        this.referencia = referencia;
    }

    public TipoAvaliacao getTipo() {
        return tipo;
    }

    public void setTipo(TipoAvaliacao tipo) {
        this.tipo = tipo;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getSigla() {
        return sigla;
    }

    public void setSigla(String sigla) {
        this.sigla = sigla;
    }

    public String getOrgao() {
        return orgao;
    }

    public void setOrgao(String orgao) {
        this.orgao = orgao;
    }

    public String getBanca() {
        return banca;
    }

    public void setBanca(String banca) {
        this.banca = banca;
    }

    public String getEdital() {
        return edital;
    }

    public void setEdital(String edital) {
        this.edital = edital;
    }

    public Integer getAnoExercicio() {
        return anoExercicio;
    }

    public void setAnoExercicio(Integer anoExercicio) {
        this.anoExercicio = anoExercicio;
    }

    public Integer getAnoProva() {
        return anoProva;
    }

    public void setAnoProva(Integer anoProva) {
        this.anoProva = anoProva;
    }

    public LocalDate getDataProva() {
        return dataProva;
    }

    public void setDataProva(LocalDate dataProva) {
        this.dataProva = dataProva;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getUrlEdital() {
        return urlEdital;
    }

    public void setUrlEdital(String urlEdital) {
        this.urlEdital = urlEdital;
    }

    public StatusConcurso getStatus() {
        return status;
    }

    public Instant getDataInclusao() {
        return dataInclusao;
    }

    public Instant getDataAtualizacao() {
        return dataAtualizacao;
    }

    public Long getIdUsuarioInclusao() {
        return idUsuarioInclusao;
    }

    public void setIdUsuarioInclusao(Long idUsuarioInclusao) {
        this.idUsuarioInclusao = idUsuarioInclusao;
    }

    public Long getIdUsuarioAtualizacao() {
        return idUsuarioAtualizacao;
    }

    public void setIdUsuarioAtualizacao(Long idUsuarioAtualizacao) {
        this.idUsuarioAtualizacao = idUsuarioAtualizacao;
    }

    public Integer getVersao() {
        return versao;
    }
}
