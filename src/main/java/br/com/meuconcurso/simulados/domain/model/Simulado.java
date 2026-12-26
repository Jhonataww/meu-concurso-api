package br.com.meuconcurso.simulados.domain.model;

import java.time.Instant;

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
@Table(name = "tab_simulado")
public class Simulado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_simulado")
    private Long id;

    @Column(name = "nm_simulado", nullable = false, length = 200)
    private String nome;

    @Column(name = "ds_descricao", columnDefinition = "text")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(name = "tp_simulado", nullable = false, length = 20)
    private TipoSimulado tipo = TipoSimulado.TREINO;

    @Enumerated(EnumType.STRING)
    @Column(name = "tp_selecao", nullable = false, length = 15)
    private TipoSelecao selecao = TipoSelecao.MANUAL;

    @Enumerated(EnumType.STRING)
    @Column(name = "st_simulado", nullable = false, length = 20)
    private StatusSimulado status = StatusSimulado.RASCUNHO;

    @Column(name = "qt_tempo_limite_min")
    private Integer tempoLimiteMinutos;

    @Column(name = "qt_tentativas_permitidas")
    private Integer tentativasPermitidas;

    @Column(name = "qt_questoes_sortear")
    private Integer questoesSortear;

    @Column(name = "fl_exibir_gabarito", nullable = false)
    private Boolean exibirGabarito = Boolean.FALSE;

    @Column(name = "id_usuario_criacao", updatable = false)
    private Long idUsuarioCriacao;

    @Column(name = "dt_disponivel_inicio")
    private Instant disponivelInicio;

    @Column(name = "dt_disponivel_fim")
    private Instant disponivelFim;

    @Column(name = "dt_inclusao", nullable = false, updatable = false)
    private Instant dataInclusao;

    @Column(name = "dt_atualizacao")
    private Instant dataAtualizacao;

    @Version
    @Column(name = "nr_versao", nullable = false)
    private Integer versao;

    public Simulado() {
    }

    @PrePersist
    void aoIncluir() {
        dataInclusao = Instant.now();
    }

    @PreUpdate
    void aoAtualizar() {
        dataAtualizacao = Instant.now();
    }

    public void validarConfiguracao() {
        if (selecao == TipoSelecao.MANUAL && questoesSortear != null) {
            throw new RegraNegocioException("Simulado com seleção manual não deve informar quantidade a sortear.");
        }
        if (selecao == TipoSelecao.ALEATORIA && (questoesSortear == null || questoesSortear <= 0)) {
            throw new RegraNegocioException("Simulado aleatório deve informar a quantidade de questões a sortear.");
        }
        if (disponivelInicio != null && disponivelFim != null && disponivelFim.isBefore(disponivelInicio)) {
            throw new RegraNegocioException("O fim da disponibilidade deve ser posterior ao início.");
        }
    }

    public void exigirRascunho() {
        if (status != StatusSimulado.RASCUNHO) {
            throw new RegraNegocioException("Somente simulados em rascunho podem ter a estrutura alterada.");
        }
    }

    public void publicar() {
        exigirRascunho();
        status = StatusSimulado.PUBLICADO;
    }

    public void encerrar() {
        if (status != StatusSimulado.PUBLICADO) {
            throw new RegraNegocioException("Somente simulados publicados podem ser encerrados.");
        }
        status = StatusSimulado.ENCERRADO;
    }

    public void inativar() {
        if (status == StatusSimulado.INATIVO) {
            throw new RegraNegocioException("O simulado já está inativo.");
        }
        status = StatusSimulado.INATIVO;
    }

    public void exigirDisponivelEm(Instant agora) {
        if (status != StatusSimulado.PUBLICADO) {
            throw new RegraNegocioException("O simulado não está publicado.");
        }
        if (disponivelInicio != null && agora.isBefore(disponivelInicio)) {
            throw new RegraNegocioException("O simulado ainda não está disponível.");
        }
        if (disponivelFim != null && agora.isAfter(disponivelFim)) {
            throw new RegraNegocioException("O período de disponibilidade do simulado terminou.");
        }
    }

    public Instant limiteDe(Instant inicio) {
        return tempoLimiteMinutos == null ? null : inicio.plusSeconds(tempoLimiteMinutos * 60L);
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public TipoSimulado getTipo() {
        return tipo;
    }

    public void setTipo(TipoSimulado tipo) {
        this.tipo = tipo;
    }

    public TipoSelecao getSelecao() {
        return selecao;
    }

    public void setSelecao(TipoSelecao selecao) {
        this.selecao = selecao;
    }

    public StatusSimulado getStatus() {
        return status;
    }

    public Integer getTempoLimiteMinutos() {
        return tempoLimiteMinutos;
    }

    public void setTempoLimiteMinutos(Integer tempoLimiteMinutos) {
        this.tempoLimiteMinutos = tempoLimiteMinutos;
    }

    public Integer getTentativasPermitidas() {
        return tentativasPermitidas;
    }

    public void setTentativasPermitidas(Integer tentativasPermitidas) {
        this.tentativasPermitidas = tentativasPermitidas;
    }

    public Integer getQuestoesSortear() {
        return questoesSortear;
    }

    public void setQuestoesSortear(Integer questoesSortear) {
        this.questoesSortear = questoesSortear;
    }

    public boolean isExibirGabarito() {
        return Boolean.TRUE.equals(exibirGabarito);
    }

    public void setExibirGabarito(boolean exibirGabarito) {
        this.exibirGabarito = exibirGabarito;
    }

    public Long getIdUsuarioCriacao() {
        return idUsuarioCriacao;
    }

    public void setIdUsuarioCriacao(Long idUsuarioCriacao) {
        this.idUsuarioCriacao = idUsuarioCriacao;
    }

    public Instant getDisponivelInicio() {
        return disponivelInicio;
    }

    public void setDisponivelInicio(Instant disponivelInicio) {
        this.disponivelInicio = disponivelInicio;
    }

    public Instant getDisponivelFim() {
        return disponivelFim;
    }

    public void setDisponivelFim(Instant disponivelFim) {
        this.disponivelFim = disponivelFim;
    }

    public Instant getDataInclusao() {
        return dataInclusao;
    }

    public Instant getDataAtualizacao() {
        return dataAtualizacao;
    }

    public Integer getVersao() {
        return versao;
    }
}
