package com.example.studyhub.service;

import java.time.LocalDate;

/** Repetição espaçada dos cartões: quanto mais o aluno lembra, mais tempo o cartão demora a voltar. */
public final class FlashcardCalendario {

    public enum Avaliacao { NAO_LEMBREI, DIFICIL, LEMBREI }

    public record Agenda(int etapa, LocalDate proximaRevisao) {}

    private static final int[] INTERVALOS = {3, 7, 15, 30, 60, 120};

    private FlashcardCalendario() {}

    public static Agenda agendar(int etapa, Avaliacao avaliacao, LocalDate hoje) {
        return switch (avaliacao) {
            // Continua pendente hoje: a tela mostra de novo no fim da fila
            case NAO_LEMBREI -> new Agenda(0, hoje);
            case DIFICIL -> new Agenda(Math.max(0, etapa - 1), hoje.plusDays(1));
            case LEMBREI -> new Agenda(etapa + 1, hoje.plusDays(INTERVALOS[Math.min(etapa, INTERVALOS.length - 1)]));
        };
    }
}
