package com.example.studyhub.service;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrilhaProvaTest {

    @Test
    void priorizaQuestoesAindaNaoRespondidas() {
        List<String> prova = TrilhaProva.sortear(
                List.of("a", "b", "c", "d"), Set.of("a", "b"), 3, new Random(1));

        assertEquals(3, new HashSet<>(prova).size());
        assertTrue(prova.containsAll(List.of("c", "d")));
    }

    @Test
    void usaOQueHouverQuandoFaltamQuestoes() {
        assertEquals(1, TrilhaProva.sortear(List.of("a"), Set.of(), 8, new Random(1)).size());
    }

    @Test
    void segueAsRegrasDaProva() {
        assertEquals(300, TrilhaProva.duracaoMinutos(80));
        assertEquals(40, TrilhaProva.acertosParaPassar(80));
        assertEquals(38, TrilhaProva.duracaoMinutos(10));
        assertEquals(5, TrilhaProva.acertosParaPassar(9));
        assertEquals(80, TrilhaCatalogo.buscar("oab").orElseThrow().disciplinas().stream()
                .mapToInt(TrilhaCatalogo.Disciplina::questoesNaProva).sum());
    }
}
