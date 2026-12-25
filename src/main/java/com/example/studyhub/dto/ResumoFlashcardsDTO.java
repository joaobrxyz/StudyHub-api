package com.example.studyhub.dto;

import java.util.List;

/** Limites são null para quem é Premium. */
public record ResumoFlashcardsDTO(int paraHoje, Integer restantesHoje, int proprios, Integer limiteProprios,
                                  List<Materia> materias) {

    public record Materia(String trilha, String disciplina, String titulo, int total, int paraHoje, int novos) {}
}
