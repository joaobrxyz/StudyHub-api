package com.example.studyhub.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** Um aparelho conectado. O id é o hash do código que fica no cookie, e não o código. */
@Document(collection = "sessoes")
public class Sessao {

    @Id
    private String id;
    private String usuarioId;
    private boolean manterConectado;
    private String aparelho;
    private Instant ultimoUso;
    private Instant expiraEm;

    public Sessao() {}

    public Sessao(String id, String usuarioId, boolean manterConectado, String aparelho) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.manterConectado = manterConectado;
        this.aparelho = aparelho;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUsuarioId() { return usuarioId; }
    public void setUsuarioId(String usuarioId) { this.usuarioId = usuarioId; }
    public boolean isManterConectado() { return manterConectado; }
    public void setManterConectado(boolean manterConectado) { this.manterConectado = manterConectado; }
    public String getAparelho() { return aparelho; }
    public void setAparelho(String aparelho) { this.aparelho = aparelho; }
    public Instant getUltimoUso() { return ultimoUso; }
    public void setUltimoUso(Instant ultimoUso) { this.ultimoUso = ultimoUso; }
    public Instant getExpiraEm() { return expiraEm; }
    public void setExpiraEm(Instant expiraEm) { this.expiraEm = expiraEm; }
}
