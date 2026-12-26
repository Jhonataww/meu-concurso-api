ALTER TABLE tab_resposta_questao
    ADD COLUMN id_usuario_avaliador BIGINT;

ALTER TABLE tab_tentativa
    ADD CONSTRAINT fk_tentativa_usuario
        FOREIGN KEY (id_usuario)
        REFERENCES tab_usuario (id_usuario);

ALTER TABLE tab_resposta_questao
    ADD CONSTRAINT fk_resposta_usuario_avaliador
        FOREIGN KEY (id_usuario_avaliador)
        REFERENCES tab_usuario (id_usuario);

ALTER TABLE tab_simulado
    ADD CONSTRAINT fk_simulado_usuario_criacao
        FOREIGN KEY (id_usuario_criacao)
        REFERENCES tab_usuario (id_usuario);

ALTER TABLE tab_concurso
    ADD CONSTRAINT fk_concurso_usuario_inclusao
        FOREIGN KEY (id_usuario_inclusao)
        REFERENCES tab_usuario (id_usuario),
    ADD CONSTRAINT fk_concurso_usuario_atualizacao
        FOREIGN KEY (id_usuario_atualizacao)
        REFERENCES tab_usuario (id_usuario);

ALTER TABLE tab_questao
    ADD CONSTRAINT fk_questao_usuario_inclusao
        FOREIGN KEY (id_usuario_inclusao)
        REFERENCES tab_usuario (id_usuario),
    ADD CONSTRAINT fk_questao_usuario_atualizacao
        FOREIGN KEY (id_usuario_atualizacao)
        REFERENCES tab_usuario (id_usuario);

ALTER TABLE tab_alternativa
    ADD CONSTRAINT fk_alternativa_usuario_inclusao
        FOREIGN KEY (id_usuario_inclusao)
        REFERENCES tab_usuario (id_usuario),
    ADD CONSTRAINT fk_alternativa_usuario_atualizacao
        FOREIGN KEY (id_usuario_atualizacao)
        REFERENCES tab_usuario (id_usuario);

ALTER TABLE tab_simulado
    DROP CONSTRAINT ck_simulado_selecao_qt,
    ADD CONSTRAINT ck_simulado_selecao_qt
        CHECK (
            (tp_selecao = 'MANUAL' AND qt_questoes_sortear IS NULL)
            OR
            (tp_selecao = 'ALEATORIA'
                AND qt_questoes_sortear IS NOT NULL
                AND qt_questoes_sortear > 0)
        );

CREATE INDEX ix_questao_disciplina_assunto
    ON tab_questao (nm_disciplina, nm_assunto);

CREATE INDEX ix_concurso_tipo_ano
    ON tab_concurso (tp_avaliacao, ano_prova);
