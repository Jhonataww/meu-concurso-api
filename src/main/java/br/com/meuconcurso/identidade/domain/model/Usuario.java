package br.com.meuconcurso.identidade.domain.model;

import java.time.Instant;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import br.com.meuconcurso.shared.domain.model.Perfil;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "tab_usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long id;

    @Column(name = "nm_usuario", nullable = false, length = 150)
    private String nome;

    @Column(name = "ds_login", nullable = false, length = 60)
    private String login;

    @Column(name = "ds_email", nullable = false, length = 254)
    private String email;

    @Column(name = "ds_senha_hash", nullable = false, length = 255)
    private String senhaHash;

    @Column(name = "fl_ativo", nullable = false)
    private Boolean ativo = Boolean.TRUE;

    @Column(name = "qt_falhas_login", nullable = false)
    private Integer falhasLogin = 0;

    @Column(name = "dt_bloqueio_ate")
    private Instant bloqueadoAte;

    @Column(name = "dt_ultimo_login")
    private Instant ultimoLogin;

    @Column(name = "dt_alteracao_senha")
    private Instant alteracaoSenha;

    @Column(name = "dt_inclusao", nullable = false, updatable = false)
    private Instant dataInclusao;

    @Column(name = "dt_atualizacao")
    private Instant dataAtualizacao;

    @Version
    @Column(name = "nr_versao", nullable = false)
    private Integer versao;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "tab_usuario_perfil", joinColumns = @JoinColumn(name = "id_usuario"))
    @Enumerated(EnumType.STRING)
    @Column(name = "cd_perfil", nullable = false, length = 20)
    private Set<Perfil> perfis = new HashSet<>();

    protected Usuario() {
    }

    public Usuario(String nome, String login, String email, String senhaHash, Set<Perfil> perfis) {
        this.nome = nome.trim();
        this.login = normalizar(login);
        this.email = normalizar(email);
        this.senhaHash = senhaHash;
        this.perfis = perfis.isEmpty() ? EnumSet.of(Perfil.ALUNO) : EnumSet.copyOf(perfis);
    }

    public static String normalizar(String valor) {
        return valor == null ? null : valor.trim().toLowerCase(Locale.ROOT);
    }

    @PrePersist
    void aoIncluir() {
        dataInclusao = Instant.now();
    }

    @PreUpdate
    void aoAtualizar() {
        dataAtualizacao = Instant.now();
    }

    public boolean bloqueadoEm(Instant agora) {
        return bloqueadoAte != null && bloqueadoAte.isAfter(agora);
    }

    public void registrarFalhaLogin(int maximoTentativas, Instant bloquearAte) {
        falhasLogin = falhasLogin + 1;
        if (falhasLogin >= maximoTentativas) {
            bloqueadoAte = bloquearAte;
            falhasLogin = 0;
        }
    }

    public void registrarLogin(Instant agora) {
        falhasLogin = 0;
        bloqueadoAte = null;
        ultimoLogin = agora;
    }

    public void alterarSenha(String novoHash, Instant agora) {
        senhaHash = novoHash;
        alteracaoSenha = agora;
        falhasLogin = 0;
        bloqueadoAte = null;
    }

    public void definirAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getLogin() {
        return login;
    }

    public String getEmail() {
        return email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public boolean isAtivo() {
        return Boolean.TRUE.equals(ativo);
    }

    public Integer getFalhasLogin() {
        return falhasLogin;
    }

    public Instant getBloqueadoAte() {
        return bloqueadoAte;
    }

    public Instant getUltimoLogin() {
        return ultimoLogin;
    }

    public Instant getDataInclusao() {
        return dataInclusao;
    }

    public Set<Perfil> getPerfis() {
        return Set.copyOf(perfis);
    }
}
