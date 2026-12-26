package br.com.meuconcurso.questoes.infrastructure.persistence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import br.com.meuconcurso.questoes.application.dto.ConcursoDtos.ConcursoFiltro;
import br.com.meuconcurso.questoes.application.dto.QuestaoDtos.QuestaoFiltro;
import br.com.meuconcurso.questoes.domain.model.Concurso;
import br.com.meuconcurso.questoes.domain.model.Questao;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;

public final class QuestaoSpecifications {

    private QuestaoSpecifications() {
    }

    public static Specification<Questao> questoes(QuestaoFiltro f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.idConcurso() != null) {
                p.add(cb.equal(root.get("concurso").get("id"), f.idConcurso()));
            }
            if (temTexto(f.disciplina())) {
                p.add(cb.equal(cb.lower(root.get("disciplina")), minusculo(f.disciplina())));
            }
            if (temTexto(f.assunto())) {
                p.add(cb.equal(cb.lower(root.get("assunto")), minusculo(f.assunto())));
            }
            if (f.dificuldade() != null) {
                p.add(cb.equal(root.get("dificuldade"), f.dificuldade()));
            }
            if (f.status() != null) {
                p.add(cb.equal(root.get("status"), f.status()));
            }
            if (f.tipo() != null) {
                p.add(cb.equal(root.get("tipo"), f.tipo()));
            }
            if (f.origem() != null) {
                p.add(cb.equal(root.get("origem"), f.origem()));
            }
            if (temTexto(f.texto())) {
                p.add(contem(cb, root.get("enunciado"), f.texto()));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }

    public static Specification<Concurso> concursos(ConcursoFiltro f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.tipo() != null) {
                p.add(cb.equal(root.get("tipo"), f.tipo()));
            }
            if (temTexto(f.banca())) {
                p.add(contem(cb, root.get("banca"), f.banca()));
            }
            if (temTexto(f.orgao())) {
                p.add(contem(cb, root.get("orgao"), f.orgao()));
            }
            if (f.ano() != null) {
                p.add(cb.equal(root.get("anoProva"), f.ano()));
            }
            if (f.status() != null) {
                p.add(cb.equal(root.get("status"), f.status()));
            }
            if (temTexto(f.texto())) {
                p.add(cb.or(contem(cb, root.get("nome"), f.texto()), contem(cb, root.get("sigla"), f.texto())));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }

    private static Predicate contem(CriteriaBuilder cb, Expression<String> campo, String valor) {
        String escapado = minusculo(valor).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return cb.like(cb.lower(campo), "%" + escapado + "%", '\\');
    }

    private static boolean temTexto(String valor) {
        return valor != null && !valor.isBlank();
    }

    private static String minusculo(String valor) {
        return valor.trim().toLowerCase(Locale.ROOT);
    }
}
