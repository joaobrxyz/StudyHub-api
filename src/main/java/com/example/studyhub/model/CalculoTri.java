package com.example.studyhub.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.util.Map;

/** Notas TRI de um dia do ENEM. Há uma por prova a cada dia: calcular de novo no mesmo dia troca a anterior. */
@Document(collection = "calculos_tri")
public class CalculoTri {

    @Id
    private String id;
    @Indexed
    private String usuarioId;
    private int ano;
    private int dia;
    private String cor;
    private String idioma; // Null no dia sem língua estrangeira
    private String respostas;
    private LocalDate data;
    private Map<String, Double> notas; // Por área, como "MT"

    public CalculoTri() {}

    public CalculoTri(String usuarioId, int ano, int dia, String cor, String idioma, String respostas,
                      LocalDate data, Map<String, Double> notas) {
        this.id = usuarioId + ":" + ano + ":" + dia + ":" + data;
        this.usuarioId = usuarioId;
        this.ano = ano;
        this.dia = dia;
        this.cor = cor;
        this.idioma = idioma;
        this.respostas = respostas;
        this.data = data;
        this.notas = notas;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUsuarioId() { return usuarioId; }
    public void setUsuarioId(String usuarioId) { this.usuarioId = usuarioId; }
    public int getAno() { return ano; }
    public void setAno(int ano) { this.ano = ano; }
    public int getDia() { return dia; }
    public void setDia(int dia) { this.dia = dia; }
    public String getCor() { return cor; }
    public void setCor(String cor) { this.cor = cor; }
    public String getIdioma() { return idioma; }
    public void setIdioma(String idioma) { this.idioma = idioma; }
    public String getRespostas() { return respostas; }
    public void setRespostas(String respostas) { this.respostas = respostas; }
    public LocalDate getData() { return data; }
    public void setData(LocalDate data) { this.data = data; }
    public Map<String, Double> getNotas() { return notas; }
    public void setNotas(Map<String, Double> notas) { this.notas = notas; }
}
