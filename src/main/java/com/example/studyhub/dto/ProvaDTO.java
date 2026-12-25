package com.example.studyhub.dto;

import com.example.studyhub.model.Dificuldade;
import com.example.studyhub.model.Questao;

import java.util.List;

/** Simulado de uma trilha. "acertosParaPassar" é null quando a prova não tem um mínimo.
 * "itens" tem a matéria e o tema de cada questão, na mesma ordem de "questoes".
 */
public record ProvaDTO(String id, String nome, Dificuldade dificuldade, int duracaoMinutos, Integer acertosParaPassar,
                       List<Questao> questoes, List<Item> itens) {

    public record Item(String questaoId, String disciplina, String tituloDisciplina, String tema, String tituloTema) {}
}
