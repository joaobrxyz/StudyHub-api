package com.example.studyhub.dto;

import java.util.List;

/** "restantesHoje" é null para quem não tem limite. */
public record ResumoFlashcardsDTO(int paraHoje, Integer restantesHoje, List<Materia> materias) {

    public record Materia(String trilha, String disciplina, String titulo, int total, int paraHoje, int novos) {}
}
