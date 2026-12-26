package br.com.meuconcurso.simulados.domain.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import br.com.meuconcurso.shared.domain.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "tab_tentativa")
public class Tentativa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tentativa")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_simulado", nullable = false, updatable = false)
    private Simulado simulado;

    @Column(name = "id_usuario", nullable = false, updatable = false)
    private Long idUsuario;

    @Column(name = "dt_inicio", nullable = false, updatable = false)
    private Instant inicio;

    @Column(name = "dt_finalizacao")
    private Instant finalizacao;

    @Enumerated(EnumType.STRING)
    @Column(name = "st_tentativa", nullable = false, length = 25)
    private StatusTentativa status = StatusTentativa.EM_ANDAMENTO;

    @Column(name = "qt_acertos", nullable = false)
    private Integer acertos = 0;

    @Column(name = "qt_erros", nullable = false)
    private Integer erros = 0;

    @Column(name = "qt_nao_respondidas", nullable = false)
    private Integer naoRespondidas = 0;

    @Column(name = "qt_pendentes_correcao", nullable = false)
    private Integer pendentesCorrecao = 0;

    @Column(name = "vl_pontuacao", nullable = false, precision = 12, scale = 2)
    private BigDecimal pontuacao = BigDecimal.ZERO;

    @Column(name = "vl_percentual", nullable = false, precision = 5, scale = 2)
    private BigDecimal percentual = BigDecimal.ZERO;

    @Column(name = "nr_tempo_gasto_seg")
    private Integer tempoGastoSegundos;

    @Column(name = "dt_inclusao", nullable = false, updatable = false)
    private Instant dataInclusao;

    @Column(name = "dt_atualizacao")
    private Instant dataAtualizacao;

    protected Tentativa() {
    }

    public Tentativa(Simulado simulado, Long idUsuario, Instant inicio) {
        this.simulado = simulado;
        this.idUsuario = idUsuario;
        this.inicio = inicio;
    }

    @PrePersist
    void aoIncluir() {
        dataInclusao = Instant.now();
    }

    @PreUpdate
    void aoAtualizar() {
        dataAtualizacao = Instant.now();
    }

    public boolean emAndamento() {
        return status == StatusTentativa.EM_ANDAMENTO;
    }

    public Instant limite() {
        return simulado.limiteDe(inicio);
    }

    public boolean tempoEsgotadoEm(Instant agora) {
        Instant limite = limite();
        return limite != null && agora.isAfter(limite);
    }

    public void exigirEmAndamento() {
        if (!emAndamento()) {
            throw new RegraNegocioException("A tentativa não está em andamento e não aceita alterações.");
        }
    }

    public void finalizar(ResultadoTentativa resultado, Instant agora) {
        exigirEmAndamento();
        Instant limite = limite();
        finalizacao = limite != null && agora.isAfter(limite) ? limite : agora;
        tempoGastoSegundos = (int) Duration.between(inicio, finalizacao).toSeconds();
        aplicar(resultado);
    }

    public void recalcularAposCorrecao(ResultadoTentativa resultado) {
        if (status != StatusTentativa.AGUARDANDO_CORRECAO) {
            throw new RegraNegocioException("A tentativa não está aguardando correção.");
        }
        aplicar(resultado);
    }

    private void aplicar(ResultadoTentativa resultado) {
        acertos = resultado.acertos();
        erros = resultado.erros();
        naoRespondidas = resultado.naoRespondidas();
        pendentesCorrecao = resultado.pendentes();
        pontuacao = resultado.pontuacao();
        percentual = resultado.percentual();
        status = resultado.pendentes() > 0 ? StatusTentativa.AGUARDANDO_CORRECAO : StatusTentativa.CONCLUIDA;
    }

    public Long getId() {
        return id;
    }

    public Simulado getSimulado() {
        return simulado;
    }

    public Long getIdUsuario() {
        return idUsuario;
    }

    public Instant getInicio() {
        return inicio;
    }

    public Instant getFinalizacao() {
        return finalizacao;
    }

    public StatusTentativa getStatus() {
        return status;
    }

    public Integer getAcertos() {
        return acertos;
    }

    public Integer getErros() {
        return erros;
    }

    public Integer getNaoRespondidas() {
        return naoRespondidas;
    }

    public Integer getPendentesCorrecao() {
        return pendentesCorrecao;
    }

    public BigDecimal getPontuacao() {
        return pontuacao;
    }

    public BigDecimal getPercentual() {
        return percentual;
    }

    public Integer getTempoGastoSegundos() {
        return tempoGastoSegundos;
    }
}
