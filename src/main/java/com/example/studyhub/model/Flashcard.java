package com.example.studyhub.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Cartão de estudo. Sem "usuarioId", é um cartão pronto, visível para todos depois de publicado. */
@Document(collection = "flashcards")
public class Flashcard {

    @Id
    private String id;
    private String usuarioId;
    private String trilha;
    private String disciplina;
    private String tema;
    private String frente;
    private String verso;
    private String fonte; // Ex: "Estatuto da OAB, art. 22"
    private String questaoId; // Questão que deu origem ao cartão, se houver
    private boolean publicado;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUsuarioId() { return usuarioId; }
    public void setUsuarioId(String usuarioId) { this.usuarioId = usuarioId; }
    public String getTrilha() { return trilha; }
    public void setTrilha(String trilha) { this.trilha = trilha; }
    public String getDisciplina() { return disciplina; }
    public void setDisciplina(String disciplina) { this.disciplina = disciplina; }
    public String getTema() { return tema; }
    public void setTema(String tema) { this.tema = tema; }
    public String getFrente() { return frente; }
    public void setFrente(String frente) { this.frente = frente; }
    public String getVerso() { return verso; }
    public void setVerso(String verso) { this.verso = verso; }
    public String getFonte() { return fonte; }
    public void setFonte(String fonte) { this.fonte = fonte; }
    public String getQuestaoId() { return questaoId; }
    public void setQuestaoId(String questaoId) { this.questaoId = questaoId; }
    public boolean isPublicado() { return publicado; }
    public void setPublicado(boolean publicado) { this.publicado = publicado; }
}
