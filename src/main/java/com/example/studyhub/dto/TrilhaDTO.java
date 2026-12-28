package com.example.studyhub.dto;

import com.example.studyhub.model.PlanoTrilha.Nivel;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * "proximos" traz os primeiros temas pendentes. "temasPorDia" é o ritmo para terminar antes da prova, e fica
 * null quando o tempo muda conforme o dia: aí vale "temasNaSemana".
 */
public record TrilhaDTO(
        String slug,
        String titulo,
        LocalDate dataProva,
        List<Integer> dias,
        List<Integer> minutos,
        Map<String, Nivel> niveis,
        int totalQuestoes,
        int respondidas,
        int acertos,
        int revisoesPendentes,
        int totalTemas,
        int temasConcluidos,
        Integer temasPorDia,
        int temasNaSemana,
        boolean faltaTempo,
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
