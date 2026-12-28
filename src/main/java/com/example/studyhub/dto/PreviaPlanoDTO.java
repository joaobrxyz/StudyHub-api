package com.example.studyhub.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Plano de estudos de quem ainda não começou a trilha. "semana" traz os próximos 7 dias, inclusive os livres.
 * "terminaEm" é o dia do último tema: dele até a prova sobra tempo para revisar.
 */
public record PreviaPlanoDTO(String trilha, LocalDate dataProva, int diasParaProva, int totalTemas,
                             int temasPorDia, LocalDate terminaEm, List<Dia> semana) {

    /** "temas" pode ser menor que "totalTemas" quando a prova está muito perto. */
    public record Dia(LocalDate data, boolean livre, int totalTemas, List<Tema> temas) {}

    public record Tema(String tituloDisciplina, String titulo, int totalQuestoes) {}
}
