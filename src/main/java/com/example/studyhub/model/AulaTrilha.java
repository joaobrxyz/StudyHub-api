package com.example.studyhub.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Aula do YouTube escolhida à mão para um tema. O id é "trilha:disciplina:tema", então há uma por tema. */
@Document(collection = "aulas_trilha")
public class AulaTrilha {

    @Id
    private String id;
    private String videoId;
    private String titulo;
    private String canal;

    public AulaTrilha() {}

    public AulaTrilha(String trilha, String disciplina, String tema, String videoId, String titulo, String canal) {
        this.id = chave(trilha, disciplina, tema);
        this.videoId = videoId;
        this.titulo = titulo;
        this.canal = canal;
    }

    public static String chave(String trilha, String disciplina, String tema) {
        return trilha + ":" + disciplina + ":" + tema;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getVideoId() { return videoId; }
    public void setVideoId(String videoId) { this.videoId = videoId; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getCanal() { return canal; }
    public void setCanal(String canal) { this.canal = canal; }
}
