package br.com.meuconcurso.simulados.domain.model;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.meuconcurso.questoes.domain.model.Questao;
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
@Table(name = "tab_resposta_questao")
public class RespostaQuestao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resposta")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_tentativa", nullable = false, updatable = false)
    private Tentativa tentativa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_simulado", nullable = false, updatable = false)
    private Simulado simulado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_questao", nullable = false, updatable = false)
    private Questao questao;

    @Column(name = "nr_ordem_apresentacao", nullable = false, updatable = false)
    private Integer ordemApresentacao;

    @Column(name = "vl_pontos", nullable = false, updatable = false, precision = 10, scale = 2)
    private BigDecimal pontos;

    @Column(name = "fl_respondida", nullable = false)
    private Boolean respondida = Boolean.FALSE;

    @Column(name = "fl_correta")
    private Boolean correta;

    @Column(name = "ds_resposta_texto", columnDefinition = "text")
    private String respostaTexto;

    @Column(name = "ds_feedback_correcao", columnDefinition = "text")
    private String feedbackCorrecao;

    @Column(name = "nr_tempo_gasto_seg")
    private Integer tempoGastoSegundos;

    @Column(name = "dt_inclusao", nullable = false, updatable = false)
    private Instant dataInclusao;

    @Column(name = "dt_resposta")
    private Instant dataResposta;

    @Column(name = "dt_avaliacao_manual")
    private Instant dataAvaliacaoManual;

    @Column(name = "id_usuario_avaliador")
    private Long idUsuarioAvaliador;

    protected RespostaQuestao() {
    }

    public RespostaQuestao(Tentativa tentativa, Questao questao, Integer ordemApresentacao, BigDecimal pontos) {
        this.tentativa = tentativa;
        this.simulado = tentativa.getSimulado();
        this.questao = questao;
        this.ordemApresentacao = ordemApresentacao;
        this.pontos = pontos;
    }

    @PrePersist
    void aoIncluir() {
        dataInclusao = Instant.now();
    }

    public void registrar(boolean respondida, String texto, Integer tempoGasto, Instant agora) {
        this.respondida = respondida;
        this.respostaTexto = respondida ? texto : null;
        this.correta = null;
        this.dataResposta = agora;
        if (tempoGasto != null) {
            this.tempoGastoSegundos = (this.tempoGastoSegundos == null ? 0 : this.tempoGastoSegundos) + tempoGasto;
        }
    }

    public void definirCorrecaoAutomatica(Boolean correta) {
        this.correta = isRespondida() ? correta : null;
    }

    public void registrarCorrecaoManual(boolean correta, String feedback, Long idAvaliador, Instant agora) {
        this.correta = correta;
        this.feedbackCorrecao = feedback;
        this.idUsuarioAvaliador = idAvaliador;
        this.dataAvaliacaoManual = agora;
    }

    public boolean pendenteCorrecao() {
        return isRespondida() && correta == null;
    }

    public Long getId() {
        return id;
    }

    public Tentativa getTentativa() {
        return tentativa;
    }

    public Questao getQuestao() {
        return questao;
    }

    public Integer getOrdemApresentacao() {
        return ordemApresentacao;
    }

    public BigDecimal getPontos() {
        return pontos;
    }

    public boolean isRespondida() {
        return Boolean.TRUE.equals(respondida);
    }

    public Boolean getCorreta() {
        return correta;
    }

    public String getRespostaTexto() {
        return respostaTexto;
    }

    public String getFeedbackCorrecao() {
        return feedbackCorrecao;
    }

    public Integer getTempoGastoSegundos() {
        return tempoGastoSegundos;
    }

    public Instant getDataResposta() {
        return dataResposta;
    }

    public Instant getDataAvaliacaoManual() {
        return dataAvaliacaoManual;
    }

    public Long getIdUsuarioAvaliador() {
        return idUsuarioAvaliador;
    }
}
