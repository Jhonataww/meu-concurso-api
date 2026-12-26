package br.com.meuconcurso.simulados.domain.model;

import br.com.meuconcurso.questoes.domain.model.Alternativa;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "tab_resposta_alternativa")
public class RespostaAlternativa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resposta_alternativa")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_resposta", nullable = false, updatable = false)
    private RespostaQuestao resposta;

    @Column(name = "id_questao", nullable = false, updatable = false)
    private Long idQuestao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_alternativa", nullable = false, updatable = false)
    private Alternativa alternativa;

    protected RespostaAlternativa() {
    }

    public RespostaAlternativa(RespostaQuestao resposta, Alternativa alternativa) {
        this.resposta = resposta;
        this.idQuestao = resposta.getQuestao().getId();
        this.alternativa = alternativa;
    }

    public Long getId() {
        return id;
    }

    public RespostaQuestao getResposta() {
        return resposta;
    }

    public Long getIdQuestao() {
        return idQuestao;
    }

    public Alternativa getAlternativa() {
        return alternativa;
    }
}
