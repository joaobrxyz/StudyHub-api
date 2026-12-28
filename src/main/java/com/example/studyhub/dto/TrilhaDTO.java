package com.example.studyhub.dto;

import java.time.LocalDate;
import java.util.List;

/** "proximos" traz os primeiros temas pendentes e "temasPorDia" o ritmo para terminar antes da prova. */
public record TrilhaDTO(
        String slug,
        String titulo,
        LocalDate dataProva,
        List<Integer> dias,
        int totalQuestoes,
        int respondidas,
        int acertos,
        int revisoesPendentes,
        int totalTemas,
        int temasConcluidos,
        Integer temasPorDia,
        List<ProximoTema> proximos,
        List<DisciplinaResumo> disciplinas
) {
    public record ProximoTema(String disciplina, String tituloDisciplina, String tema, String titulo) {}

    public record DisciplinaResumo(
            String slug,
            String titulo,
            String grupo,
            int questoesNaProva,
            int totalQuestoes,
            int respondidas,
            int acertos,
            int totalTemas,
            int temasConcluidos
    ) {}
}
