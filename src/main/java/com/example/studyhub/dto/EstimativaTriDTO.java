package com.example.studyhub.dto;

import java.util.List;

/** Nota estimada de um simulado. "foraDaConta" são as questões sem parâmetros do Inep. */
public record EstimativaTriDTO(List<Area> areas, int foraDaConta) {

    /** O nível real fica entre "de" e "ate" em cerca de 2 a cada 3 vezes. */
    public record Area(String codigo, String titulo, double nota, double de, double ate, int questoes) {}
}
