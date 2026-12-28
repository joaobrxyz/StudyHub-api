package com.example.studyhub.dto;

import java.time.LocalDate;
import java.util.List;

public record DisciplinaTrilhaDTO(
        String slug,
        String titulo,
        int questoesNaProva,
        String lei,
        String leiUrl,
        String proximoTema,
        List<TemaResumo> temas
) {
    public record TemaResumo(
            String slug,
            String titulo,
            String baseLegal,
            int totalQuestoes,
            int respondidas,
            int acertos,
            boolean temAula,
            LocalDate dataSugerida,
            boolean pulado
    ) {}
}
