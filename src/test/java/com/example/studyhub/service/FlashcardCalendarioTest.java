package com.example.studyhub.service;

import com.example.studyhub.service.FlashcardCalendario.Agenda;
import com.example.studyhub.service.FlashcardCalendario.Avaliacao;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FlashcardCalendarioTest {

    private final LocalDate hoje = LocalDate.of(2027, 1, 10);

    @Test
    void intervaloCresceACadaVezQueLembra() {
        int etapa = 0;
        for (int dias : new int[]{3, 7, 15, 30, 60, 120, 120}) {
            Agenda agenda = FlashcardCalendario.agendar(etapa, Avaliacao.LEMBREI, hoje);
            assertEquals(hoje.plusDays(dias), agenda.proximaRevisao());
            etapa = agenda.etapa();
        }
    }

    @Test
    void quemNaoLembraRecomecaNoMesmoDia() {
        assertEquals(new Agenda(0, hoje), FlashcardCalendario.agendar(4, Avaliacao.NAO_LEMBREI, hoje));
    }

    @Test
    void lembrarComDificuldadeVoltaAmanhaEPerdeUmaEtapa() {
        assertEquals(new Agenda(3, hoje.plusDays(1)), FlashcardCalendario.agendar(4, Avaliacao.DIFICIL, hoje));
        assertEquals(new Agenda(0, hoje.plusDays(1)), FlashcardCalendario.agendar(0, Avaliacao.DIFICIL, hoje));
    }
}
