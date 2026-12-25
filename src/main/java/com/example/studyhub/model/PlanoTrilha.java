package com.example.studyhub.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

/** Data da prova de um usuário em uma trilha. O id é "usuario:trilha", então há um por par. */
@Document(collection = "planos_trilha")
public class PlanoTrilha {

    @Id
    private String id;
    private LocalDate dataProva;

    public PlanoTrilha() {}

    public PlanoTrilha(String usuarioId, String trilha, LocalDate dataProva) {
        this.id = chave(usuarioId, trilha);
        this.dataProva = dataProva;
    }

    public static String chave(String usuarioId, String trilha) {
        return usuarioId + ":" + trilha;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public LocalDate getDataProva() { return dataProva; }
    public void setDataProva(LocalDate dataProva) { this.dataProva = dataProva; }
}
