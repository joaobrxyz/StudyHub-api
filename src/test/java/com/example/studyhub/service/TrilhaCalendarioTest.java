package com.example.studyhub.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrilhaCalendarioTest {

    private final LocalDate hoje = LocalDate.of(2027, 1, 10);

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
        List<LocalDate> datas = TrilhaCalendario.distribuir(12, hoje, hoje.plusDays(67));
        assertEquals(12, datas.size());
        assertEquals(hoje, datas.get(0));
        assertEquals(hoje.plusDays(5), datas.get(1));
        assertTrue(datas.get(11).isBefore(hoje.plusDays(60)));
    }

    @Test
    void provaProximaJuntaTemasNoMesmoDiaSemPassarDaVespera() {
        List<LocalDate> datas = TrilhaCalendario.distribuir(12, hoje, hoje.plusDays(3));
        assertEquals(12, datas.size());
        assertTrue(datas.get(11).isBefore(hoje.plusDays(3)));
        assertTrue(TrilhaCalendario.distribuir(12, hoje, hoje).isEmpty());
    }

    @Test
    void ritmoArredondaParaCima() {
        assertEquals(3, TrilhaCalendario.temasPorDia(121, hoje, hoje.plusDays(67)));
        assertEquals(0, TrilhaCalendario.temasPorDia(0, hoje, hoje.plusDays(67)));
        assertEquals(null, TrilhaCalendario.temasPorDia(10, hoje, hoje));
    }

    @Test
    void metaDoDiaNaoMudaEnquantoOAlunoConclui() {
        LocalDate prova = hoje.plusDays(67);
        assertEquals(3, TrilhaCalendario.metaDoDia(121, 0, hoje, prova));
        assertEquals(3, TrilhaCalendario.metaDoDia(119, 2, hoje, prova));
        assertEquals(2, TrilhaCalendario.metaDoDia(50, 0, hoje, null));
        assertEquals(1, TrilhaCalendario.metaDoDia(1, 0, hoje, null));
        assertEquals(0, TrilhaCalendario.metaDoDia(0, 0, hoje, prova));
    }
}
