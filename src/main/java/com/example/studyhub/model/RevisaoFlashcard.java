package com.example.studyhub.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

/** Progresso de um usuário em um cartão. O id é "usuario:cartao", então há um por par. */
@Document(collection = "revisoes_flashcard")
public class RevisaoFlashcard {

    @Id
    private String id;
    private String usuarioId;
    private String flashcardId;
    private int etapa; // Quantas vezes seguidas o aluno lembrou
    private LocalDate proximaRevisao;
    private LocalDate ultimaRevisao;

    public RevisaoFlashcard() {}

    public RevisaoFlashcard(String usuarioId, String flashcardId) {
        this.id = chave(usuarioId, flashcardId);
        this.usuarioId = usuarioId;
        this.flashcardId = flashcardId;
    }

    public static String chave(String usuarioId, String flashcardId) {
        return usuarioId + ":" + flashcardId;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUsuarioId() { return usuarioId; }
    public void setUsuarioId(String usuarioId) { this.usuarioId = usuarioId; }
    public String getFlashcardId() { return flashcardId; }
    public void setFlashcardId(String flashcardId) { this.flashcardId = flashcardId; }
    public int getEtapa() { return etapa; }
    public void setEtapa(int etapa) { this.etapa = etapa; }
    public LocalDate getProximaRevisao() { return proximaRevisao; }
    public void setProximaRevisao(LocalDate proximaRevisao) { this.proximaRevisao = proximaRevisao; }
    public LocalDate getUltimaRevisao() { return ultimaRevisao; }
    public void setUltimaRevisao(LocalDate ultimaRevisao) { this.ultimaRevisao = ultimaRevisao; }
}
