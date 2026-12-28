package com.example.studyhub.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** Aviso de erro em uma questão. Some do banco quando o administrador resolve. */
@Document(collection = "reportes")
public class Reporte {

    public enum Motivo { GABARITO, TEXTO, IMAGEM, RESOLUCAO, OUTRO }

    @Id
    private String id;
    private String questaoId;
    private String slug;
    private Motivo motivo;
    private String detalhe;
    private Instant criadoEm;

    public Reporte() {}

    public Reporte(String questaoId, String slug, Motivo motivo, String detalhe, Instant criadoEm) {
        this.questaoId = questaoId;
        this.slug = slug;
        this.motivo = motivo;
        this.detalhe = detalhe;
        this.criadoEm = criadoEm;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getQuestaoId() { return questaoId; }
    public void setQuestaoId(String questaoId) { this.questaoId = questaoId; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public Motivo getMotivo() { return motivo; }
    public void setMotivo(Motivo motivo) { this.motivo = motivo; }
    public String getDetalhe() { return detalhe; }
    public void setDetalhe(String detalhe) { this.detalhe = detalhe; }
    public Instant getCriadoEm() { return criadoEm; }
    public void setCriadoEm(Instant criadoEm) { this.criadoEm = criadoEm; }
}
