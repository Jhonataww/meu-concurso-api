package br.com.meuconcurso.questoes.domain.model;

import java.math.BigDecimal;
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
import jakarta.persistence.Version;

@Entity
@Table(name = "tab_questao")
public class Questao {

    public static final String CADERNO_PADRAO = "UNICO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_questao")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_concurso")
    private Concurso concurso;

    @Enumerated(EnumType.STRING)
    @Column(name = "tp_origem", nullable = false, length = 20)
    private OrigemQuestao origem = OrigemQuestao.PROVA_OFICIAL;

    @Column(name = "cd_caderno", nullable = false, length = 30)
    private String caderno = CADERNO_PADRAO;

    @Column(name = "nr_questao")
    private Integer numero;

    @Column(name = "cd_questao_origem", length = 60)
    private String codigoOrigem;

    @Enumerated(EnumType.STRING)
    @Column(name = "tp_questao", nullable = false, length = 25)
    private TipoQuestao tipo = TipoQuestao.OBJETIVA;

    @Enumerated(EnumType.STRING)
    @Column(name = "tp_correcao", nullable = false, length = 15)
    private TipoCorrecao tipoCorrecao = TipoCorrecao.UNICA;

    @Column(name = "ds_enunciado", nullable = false, columnDefinition = "text")
    private String enunciado;

    @Column(name = "ds_texto_base", columnDefinition = "text")
    private String textoBase;

    @Column(name = "nm_disciplina", length = 120)
    private String disciplina;

    @Column(name = "nm_assunto", length = 150)
    private String assunto;

    @Enumerated(EnumType.STRING)
    @Column(name = "tp_dificuldade", nullable = false, length = 20)
    private DificuldadeQuestao dificuldade = DificuldadeQuestao.NAO_CLASSIFICADA;

    @Column(name = "vl_pontuacao", nullable = false, precision = 10, scale = 2)
    private BigDecimal pontuacao = BigDecimal.ONE;

    @Column(name = "ds_resolucao", columnDefinition = "text")
    private String resolucao;

    @Column(name = "ds_analise_professor", columnDefinition = "text")
    private String analiseProfessor;

    @Column(name = "ds_analise_ia", columnDefinition = "text")
    private String analiseIa;

    @Enumerated(EnumType.STRING)
    @Column(name = "st_analise_ia", nullable = false, length = 20)
    private StatusAnaliseIa statusAnaliseIa = StatusAnaliseIa.NAO_SOLICITADA;

    @Column(name = "nm_modelo_ia", length = 100)
    private String modeloIa;

    @Column(name = "dt_analise_ia")
    private Instant dataAnaliseIa;

    @Enumerated(EnumType.STRING)
    @Column(name = "st_questao", nullable = false, length = 20)
    private StatusQuestao status = StatusQuestao.RASCUNHO;

    @Column(name = "ds_fonte", length = 500)
    private String fonte;

    @Column(name = "url_fonte", length = 1000)
    private String urlFonte;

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

    public Questao() {
    }

    @PrePersist
    void aoIncluir() {
        dataInclusao = Instant.now();
    }

    @PreUpdate
    void aoAtualizar() {
        dataAtualizacao = Instant.now();
    }

    public void marcarPublicada() {
        if (status != StatusQuestao.RASCUNHO && status != StatusQuestao.INATIVA) {
            throw new RegraNegocioException("Não é possível publicar uma questão com status " + status + ".");
        }
        status = StatusQuestao.PUBLICADA;
    }

    public void inativar() {
        if (status == StatusQuestao.INATIVA) {
            throw new RegraNegocioException("A questão já está inativa.");
        }
        status = StatusQuestao.INATIVA;
    }

    public void anular() {
        if (status != StatusQuestao.PUBLICADA) {
            throw new RegraNegocioException("Somente questões publicadas podem ser anuladas.");
        }
        status = StatusQuestao.ANULADA;
    }

    public void iniciarAnaliseIa(String modelo) {
        statusAnaliseIa = StatusAnaliseIa.PENDENTE;
        modeloIa = modelo;
    }

    public void concluirAnaliseIa(String analise, Instant data) {
        analiseIa = analise;
        statusAnaliseIa = StatusAnaliseIa.CONCLUIDA;
        dataAnaliseIa = data;
    }

    public void falharAnaliseIa(Instant data) {
        statusAnaliseIa = StatusAnaliseIa.ERRO;
        dataAnaliseIa = data;
    }

    public boolean ehDiscursiva() {
        return tipoCorrecao == TipoCorrecao.MANUAL;
    }

    public Long getId() {
        return id;
    }

    public Concurso getConcurso() {
        return concurso;
    }

    public void setConcurso(Concurso concurso) {
        this.concurso = concurso;
    }

    public OrigemQuestao getOrigem() {
        return origem;
    }

    public void setOrigem(OrigemQuestao origem) {
        this.origem = origem;
    }

    public String getCaderno() {
        return caderno;
    }

    public void setCaderno(String caderno) {
        this.caderno = caderno == null || caderno.isBlank() ? CADERNO_PADRAO : caderno.trim();
    }

    public Integer getNumero() {
        return numero;
    }

    public void setNumero(Integer numero) {
        this.numero = numero;
    }

    public String getCodigoOrigem() {
        return codigoOrigem;
    }

    public void setCodigoOrigem(String codigoOrigem) {
        this.codigoOrigem = codigoOrigem;
    }

    public TipoQuestao getTipo() {
        return tipo;
    }

    public void setTipo(TipoQuestao tipo) {
        this.tipo = tipo;
    }

    public TipoCorrecao getTipoCorrecao() {
        return tipoCorrecao;
    }

    public void setTipoCorrecao(TipoCorrecao tipoCorrecao) {
        this.tipoCorrecao = tipoCorrecao;
    }

    public String getEnunciado() {
        return enunciado;
    }

    public void setEnunciado(String enunciado) {
        this.enunciado = enunciado;
    }

    public String getTextoBase() {
        return textoBase;
    }

    public void setTextoBase(String textoBase) {
        this.textoBase = textoBase;
    }

    public String getDisciplina() {
        return disciplina;
    }

    public void setDisciplina(String disciplina) {
        this.disciplina = disciplina;
    }

    public String getAssunto() {
        return assunto;
    }

    public void setAssunto(String assunto) {
        this.assunto = assunto;
    }

    public DificuldadeQuestao getDificuldade() {
        return dificuldade;
    }

    public void setDificuldade(DificuldadeQuestao dificuldade) {
        this.dificuldade = dificuldade;
    }

    public BigDecimal getPontuacao() {
        return pontuacao;
    }

    public void setPontuacao(BigDecimal pontuacao) {
        this.pontuacao = pontuacao;
    }

    public String getResolucao() {
        return resolucao;
    }

    public void setResolucao(String resolucao) {
        this.resolucao = resolucao;
    }

    public String getAnaliseProfessor() {
        return analiseProfessor;
    }

    public void setAnaliseProfessor(String analiseProfessor) {
        this.analiseProfessor = analiseProfessor;
    }

    public String getAnaliseIa() {
        return analiseIa;
    }

    public StatusAnaliseIa getStatusAnaliseIa() {
        return statusAnaliseIa;
    }

    public String getModeloIa() {
        return modeloIa;
    }

    public Instant getDataAnaliseIa() {
        return dataAnaliseIa;
    }

    public StatusQuestao getStatus() {
        return status;
    }

    public String getFonte() {
        return fonte;
    }

    public void setFonte(String fonte) {
        this.fonte = fonte;
    }

    public String getUrlFonte() {
        return urlFonte;
    }

    public void setUrlFonte(String urlFonte) {
        this.urlFonte = urlFonte;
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

    public void setIdUsuarioAtualizacao(Long idUsuarioAtualizacao) {
        this.idUsuarioAtualizacao = idUsuarioAtualizacao;
    }

    public Integer getVersao() {
        return versao;
    }
}
