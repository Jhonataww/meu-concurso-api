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
@Table(name = "tab_simulado_questao")
public class SimuladoQuestao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_simulado_questao")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_simulado", nullable = false, updatable = false)
    private Simulado simulado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_questao", nullable = false, updatable = false)
    private Questao questao;

    @Column(name = "nr_ordem", nullable = false)
    private Integer ordem;

    @Column(name = "vl_pontos", nullable = false, precision = 10, scale = 2)
    private BigDecimal pontos = BigDecimal.ONE;

    @Column(name = "dt_inclusao", nullable = false, updatable = false)
    private Instant dataInclusao;

    protected SimuladoQuestao() {
    }

    public SimuladoQuestao(Simulado simulado, Questao questao, Integer ordem, BigDecimal pontos) {
        this.simulado = simulado;
        this.questao = questao;
        this.ordem = ordem;
        this.pontos = pontos;
    }

    @PrePersist
    void aoIncluir() {
        dataInclusao = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Simulado getSimulado() {
        return simulado;
    }

    public Questao getQuestao() {
        return questao;
    }

    public Integer getOrdem() {
        return ordem;
    }

    public void setOrdem(Integer ordem) {
        this.ordem = ordem;
    }

    public BigDecimal getPontos() {
        return pontos;
    }

    public void setPontos(BigDecimal pontos) {
        this.pontos = pontos;
    }
}
