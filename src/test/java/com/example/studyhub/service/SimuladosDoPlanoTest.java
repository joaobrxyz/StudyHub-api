package com.example.studyhub.service;

import com.example.studyhub.model.PlanoTrilha;
import com.example.studyhub.model.RespostaDetalhe;
import com.example.studyhub.model.TentativaSimulado;
import com.example.studyhub.service.SimuladosDoPlano.Marcado;
import com.example.studyhub.service.TrilhaCatalogo.Disciplina;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimuladosDoPlanoTest {

    private final LocalDate prova = LocalDate.of(2027, 5, 9); // Domingo
    private final LocalDate inicio = prova.minusDays(70);
    private static final Map<DayOfWeek, Integer> TODOS =
            Arrays.stream(DayOfWeek.values()).collect(Collectors.toMap(d -> d, d -> 1));

    private PlanoTrilha plano(LocalDate inicio) {
        PlanoTrilha plano = new PlanoTrilha("u", "oab");
        plano.setDataProva(prova);
        plano.setInicio(inicio);
        return plano;
    }

    private static List<LocalDate> dias(List<Marcado> marcados) {
        return marcados.stream().map(Marcado::dia).toList();
    }

    @Test
    void umSimuladoACadaQuinzeDiasNoFimDeSemana() {
        List<Marcado> marcados = SimuladosDoPlano.marcar(plano(inicio), TODOS, false, inicio);
        // Prova antiga no domingo anterior; os outros, no fim de semana mais perto de cada alvo
        assertEquals(List.of(prova.minusDays(50), prova.minusDays(36), prova.minusDays(22), prova.minusDays(7)), dias(marcados));
        assertEquals(List.of(false, false, false, true), marcados.stream().map(Marcado::retaFinal).toList());
        // As datas não mudam com o passar dos dias
        assertEquals(dias(marcados), dias(SimuladosDoPlano.marcar(plano(inicio), TODOS, false, inicio.plusDays(30))));
    }

    @Test
    void respeitaOTempoAsFolgasEAEscolhaDoAluno() {
        Map<DayOfWeek, Integer> ritmo = Map.of(DayOfWeek.TUESDAY, 4, DayOfWeek.SATURDAY, 1);
        PlanoTrilha plano = plano(inicio);
        List<Marcado> marcados = SimuladosDoPlano.marcar(plano, ritmo, false, inicio);
        assertTrue(marcados.stream().allMatch(m -> m.dia().getDayOfWeek() == DayOfWeek.TUESDAY));

        Marcado primeiro = marcados.get(0);
        plano.setFolgas(new HashSet<>(Set.of(primeiro.dia())));
        assertFalse(dias(SimuladosDoPlano.marcar(plano, ritmo, false, inicio)).contains(primeiro.dia()));

        LocalDate escolhido = primeiro.dia().plusDays(2);
        plano.setMovidos(new HashMap<>(Map.of(SimuladosDoPlano.chave(primeiro.alvo()), escolhido)));
        Marcado movido = SimuladosDoPlano.marcar(plano, ritmo, false, inicio).get(0);
        assertEquals(escolhido, movido.dia());
        assertTrue(movido.movido());
    }

    @Test
    void enemTemDoisDiasNaRetaFinal() {
        List<Marcado> reta = SimuladosDoPlano.marcar(plano(inicio), TODOS, true, inicio).stream().filter(Marcado::retaFinal).toList();
        assertEquals(List.of(1, 2), reta.stream().map(Marcado::parte).toList());
        assertTrue(reta.get(0).dia().isBefore(reta.get(1).dia()));
        assertEquals(2, reta.stream().map(Marcado::alvo).distinct().toList().size());
    }

    @Test
    void planoCurtoSoTemAProvaDaRetaFinal() {
        assertEquals(List.of(prova.minusDays(3)), dias(SimuladosDoPlano.marcar(plano(prova.minusDays(13)), TODOS, false, prova.minusDays(13))));
        assertEquals(List.of(), SimuladosDoPlano.marcar(plano(prova.minusDays(4)), TODOS, false, prova.minusDays(4)));
    }

    @Test
    void ligaOSimuladoEntregueAoDoPlano() {
        List<Marcado> marcados = SimuladosDoPlano.marcar(plano(inicio), TODOS, false, inicio);
        LocalDate primeiro = marcados.get(0).dia();
        List<Marcado> feitos = SimuladosDoPlano.conferir(marcados, List.of(primeiro.plusDays(1)));
        assertEquals(primeiro.plusDays(1), feitos.get(0).quando());
        assertFalse(feitos.get(0).ocupa(primeiro));
        assertTrue(feitos.stream().skip(1).allMatch(m -> m.feitoEm() == null));

        // Um entregue só vale para um simulado do plano
        assertTrue(marcados.get(0).atrasado(primeiro.plusDays(7)));
        assertFalse(marcados.get(0).atrasado(primeiro));
        assertFalse(marcados.get(0).atrasado(primeiro.plusDays(8)));
    }

    @Test
    void resultadoAdiantaAMateriaFracaEAdiaAForte() {
        List<Disciplina> materias = TrilhaCatalogo.buscar("oab").orElseThrow().disciplinas().subList(0, 3);
        Map<Disciplina, List<String>> acervo = new HashMap<>();
        List<RespostaDetalhe> respostas = new ArrayList<>();
        int[] acertos = {1, 3, 2}; // De 4 questões
        for (int m = 0; m < 3; m++) {
            List<String> ids = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                ids.add(m + "-" + i);
                respostas.add(new RespostaDetalhe(m + "-" + i, "A", i < acertos[m], 1L));
            }
            acervo.put(materias.get(m), ids);
        }
        TentativaSimulado tentativa = new TentativaSimulado();
        tentativa.setDetalhesRespostas(respostas);
        assertEquals(Map.of(materias.get(0).slug(), 1.5, materias.get(1).slug(), 0.65),
                SimuladosDoPlano.pesos(List.of(tentativa), acervo));
        assertEquals(Map.of(), SimuladosDoPlano.pesos(List.of(new TentativaSimulado()), acervo));
    }

    @Test
    void simuladoQuaseEmBrancoNaoConta() {
        TentativaSimulado tentativa = new TentativaSimulado();
        assertFalse(SimuladosDoPlano.valeParaOPlano(tentativa));
        tentativa.setDetalhesRespostas(List.of(new RespostaDetalhe("a", "A", true, 1L),
                new RespostaDetalhe("b", "", false, 1L), new RespostaDetalhe("c", null, false, 1L)));
        assertFalse(SimuladosDoPlano.valeParaOPlano(tentativa));
        tentativa.setDetalhesRespostas(tentativa.getDetalhesRespostas().subList(0, 2));
        assertTrue(SimuladosDoPlano.valeParaOPlano(tentativa));
    }
}
