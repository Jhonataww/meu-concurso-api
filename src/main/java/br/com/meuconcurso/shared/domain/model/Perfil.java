package br.com.meuconcurso.shared.domain.model;

public enum Perfil {
    ADMIN,
    PROFESSOR,
    ALUNO;

    public String authority() {
        return "ROLE_" + name();
    }
}
