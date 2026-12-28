package com.example.studyhub.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.util.List;

/** Data da prova e dias de estudo de um usuário em uma trilha. O id é "usuario:trilha", então há um por par. */
@Document(collection = "planos_trilha")
public class PlanoTrilha {

    @Id
    private String id;
    private LocalDate dataProva;
    private List<Integer> dias; // 1 é segunda e 7 é domingo; null quando estuda todos os dias

    public PlanoTrilha() {}

    public PlanoTrilha(String usuarioId, String trilha, LocalDate dataProva, List<Integer> dias) {
        this.id = chave(usuarioId, trilha);
        this.dataProva = dataProva;
        this.dias = dias;
    }

    public static String chave(String usuarioId, String trilha) {
        return usuarioId + ":" + trilha;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public LocalDate getDataProva() { return dataProva; }
    public void setDataProva(LocalDate dataProva) { this.dataProva = dataProva; }
    public List<Integer> getDias() { return dias; }
    public void setDias(List<Integer> dias) { this.dias = dias; }
}
