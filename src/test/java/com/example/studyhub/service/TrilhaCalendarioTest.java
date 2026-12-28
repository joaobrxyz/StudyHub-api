package com.example.studyhub.service;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrilhaCalendarioTest {

    private final LocalDate hoje = LocalDate.of(2027, 1, 10); // Domingo
    private static final Set<DayOfWeek> TODOS = EnumSet.allOf(DayOfWeek.class);

    @Test
    void erroVoltaNoDiaSeguinte() {
        assertFalse(TrilhaCalendario.deveRevisar("ERROU", 1, 0, hoje, hoje));
        assertTrue(TrilhaCalendario.deveRevisar("ERROU", 1, 0, hoje.minusDays(1), hoje));
    }

    @Test
    void depoisDeAcertarOIntervaloCresce() {
        assertFalse(TrilhaCalendario.deveRevisar("ACERTOU", 1, 1, hoje.minusDays(2), hoje));
        assertTrue(TrilhaCalendario.deveRevisar("ACERTOU", 1, 1, hoje.minusDays(3), hoje));
        assertFalse(TrilhaCalendario.deveRevisar("ACERTOU", 1, 2, hoje.minusDays(6), hoje));
        assertTrue(TrilhaCalendario.deveRevisar("ACERTOU", 1, 2, hoje.minusDays(7), hoje));
        assertFalse(TrilhaCalendario.deveRevisar("ACERTOU", 1, 3, hoje.minusDays(90), hoje));
    }

    @Test
    void quemNuncaErrouNaoRevisa() {
        assertFalse(TrilhaCalendario.deveRevisar("ACERTOU", 0, 1, hoje.minusDays(30), hoje));
    }

    @Test
    void cronogramaDeixaUmaSemanaLivreAntesDaProva() {
        List<LocalDate> datas = TrilhaCalendario.distribuir(12, hoje, hoje.plusDays(67), TODOS);
        assertEquals(12, datas.size());
        assertEquals(hoje, datas.get(0));
        assertEquals(hoje.plusDays(11), datas.get(11));
        List<LocalDate> cheio = TrilhaCalendario.distribuir(120, hoje, hoje.plusDays(67), TODOS);
        assertEquals(hoje.plusDays(59), cheio.get(119));
    }

    @Test
    void provaProximaJuntaTemasNoMesmoDiaSemPassarDaVespera() {
        List<LocalDate> datas = TrilhaCalendario.distribuir(12, hoje, hoje.plusDays(3), TODOS);
        assertEquals(12, datas.size());
        assertTrue(datas.get(11).isBefore(hoje.plusDays(3)));
        assertTrue(TrilhaCalendario.distribuir(12, hoje, hoje, TODOS).isEmpty());
    }

    @Test
    void ritmoArredondaParaCima() {
        assertEquals(3, TrilhaCalendario.temasPorDia(121, hoje, hoje.plusDays(67), TODOS));
        assertEquals(0, TrilhaCalendario.temasPorDia(0, hoje, hoje.plusDays(67), TODOS));
        assertEquals(null, TrilhaCalendario.temasPorDia(10, hoje, hoje, TODOS));
    }

    @Test
    void metaDoDiaNaoMudaEnquantoOAlunoConclui() {
        LocalDate prova = hoje.plusDays(67);
        assertEquals(3, TrilhaCalendario.metaDoDia(121, 0, hoje, prova, TODOS));
        assertEquals(3, TrilhaCalendario.metaDoDia(119, 2, hoje, prova, TODOS));
        assertEquals(2, TrilhaCalendario.metaDoDia(50, 0, hoje, null, TODOS));
        assertEquals(1, TrilhaCalendario.metaDoDia(1, 0, hoje, null, TODOS));
        assertEquals(0, TrilhaCalendario.metaDoDia(0, 0, hoje, prova, TODOS));
    }

    @Test
    void soEstudaNosDiasEscolhidos() {
        Set<DayOfWeek> dias = EnumSet.of(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY);
        List<LocalDate> datas = TrilhaCalendario.distribuir(40, hoje, hoje.plusDays(67), dias);
        assertEquals(40, datas.size());
        assertTrue(datas.stream().allMatch(d -> dias.contains(d.getDayOfWeek())));
        assertEquals(hoje.plusDays(2), datas.get(0));

        // Domingo é livre; na terça, a meta é a mesma que o calendário mostra para o dia
        LocalDate prova = hoje.plusDays(67);
        assertEquals(0, TrilhaCalendario.metaDoDia(40, 0, hoje, prova, dias));
        LocalDate terca = hoje.plusDays(2);
        assertEquals((int) datas.stream().filter(terca::equals).count(),
                TrilhaCalendario.metaDoDia(40, 0, terca, prova, dias));
    }

    @Test
    void semDiaEscolhidoAntesDaProvaUsaTodos() {
        List<LocalDate> datas = TrilhaCalendario.distribuir(
                4, hoje, hoje.plusDays(2), EnumSet.of(DayOfWeek.FRIDAY));
        assertEquals(List.of(hoje, hoje, hoje.plusDays(1), hoje.plusDays(1)), datas);
    }
}
