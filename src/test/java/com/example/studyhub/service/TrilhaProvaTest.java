package com.example.studyhub.service;

import com.example.studyhub.service.TrilhaCatalogo.Trilha;
import com.example.studyhub.service.TrilhaProva.Bloco;
import com.example.studyhub.service.TrilhaProva.Prova;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrilhaProvaTest {

    @Test
    void soRepeteQuestaoQuandoAsNovasAcabam() {
        List<String> prova = TrilhaProva.sortear(Bloco.de(3, "x"),
                Map.of("x", List.of("a", "b", "c", "d")), Map.of("a", 2, "b", 1), new Random(1));

        assertEquals(3, new HashSet<>(prova).size());
        assertTrue(prova.containsAll(List.of("b", "c", "d")));
    }

    @Test
    void juntaDisciplinasDoBlocoEMantemAsQuestoesAgrupadas() {
        List<String> prova = TrilhaProva.sortear(Bloco.de(9, "x", "y"),
                Map.of("x", List.of("x1", "x2"), "y", List.of("y1", "y2")), Map.of(), new Random(1));

        assertEquals("xxyy", String.join("", prova).replaceAll("[0-9]", ""));
    }

    @Test
    void segueOFormatoDasProvas() {
        Prova oab = TrilhaProva.buscar("oab", null).orElseThrow();
        assertEquals(80, oab.totalQuestoes());
        assertEquals(300, oab.minutosPara(80));
        assertEquals(40, oab.acertosPara(80));
        assertEquals(5, oab.acertosPara(9));
        for (String dia : List.of("dia-1-ingles", "dia-1-espanhol", "dia-2")) {
            assertEquals(90, TrilhaProva.buscar("enem", dia).orElseThrow().totalQuestoes());
        }
    }

    @Test
    void todaTrilhaTemSimuladoComDisciplinasQueExistem() {
        for (Trilha trilha : TrilhaCatalogo.todas()) {
            Prova prova = TrilhaProva.buscar(trilha.slug(), null).orElseThrow();
            for (Bloco bloco : prova.blocos()) {
                for (String d : bloco.disciplinas()) assertTrue(trilha.disciplina(d).isPresent(), d);
            }
        }
        for (Bloco bloco : TrilhaProva.buscar("enem", "dia-2").orElseThrow().blocos()) {
            assertTrue(TrilhaCatalogo.buscar("enem").orElseThrow().disciplina(bloco.disciplinas().get(0)).isPresent());
        }
    }

    @Test
    void simuladoDoCursoDivideAsQuestoes() {
        assertEquals(List.of(4, 3, 3), TrilhaProva.dividir(List.of("a", "b", "c"), 10).stream().map(Bloco::quantidade).toList());
        assertEquals(2, TrilhaProva.dividir(List.of("a", "b", "c"), 2).size());
        assertEquals(75, TrilhaProva.buscar("direito", TrilhaProva.DO_CURSO).orElseThrow().minutosPara(20));
        assertEquals(30, TrilhaProva.buscar("engenharia-de-software", TrilhaProva.DO_CURSO).orElseThrow().minutosPara(10));
    }
}
