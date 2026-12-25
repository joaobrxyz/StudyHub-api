package com.example.studyhub.dto;

import com.example.studyhub.model.Dificuldade;
import com.example.studyhub.model.Questao;

import java.util.List;

/** Simulado no formato da prova. "itens" tem a matéria e o tema de cada questão, na mesma ordem de "questoes". */
public record ProvaDTO(String id, String nome, Dificuldade dificuldade, int duracaoMinutos, int acertosParaPassar,
                       List<Questao> questoes, List<Item> itens) {

    public record Item(String questaoId, String disciplina, String tituloDisciplina, String tema, String tituloTema) {}
}
