package com.example.studyhub.dto;

public record ProgressoTrilhaDTO(
        String slug,
        int totalQuestoes,
        int respondidas,
        int totalTemas,
        int temasConcluidos
) {}
