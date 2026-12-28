package com.example.studyhub.service;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrilhaCalendarioTest {

    private final LocalDate hoje = LocalDate.of(2027, 1, 10); // Domingo
    private static final Map<DayOfWeek, Integer> TODOS = umPorDia(DayOfWeek.values());

    private static Map<DayOfWeek, Integer> umPorDia(DayOfWeek... dias) {
        return Arrays.stream(dias).collect(Collectors.toMap(d -> d, d -> 1));
    }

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
    void cronogramaVaiAteARetaFinal() {
        LocalDate prova = hoje.plusDays(67);
        assertEquals(prova.minusDays(7), TrilhaCalendario.retaFinal(hoje, prova));
        List<LocalDate> datas = TrilhaCalendario.distribuir(12, hoje, prova.minusDays(7), TODOS, Set.of());
        assertEquals(12, datas.size());
        assertEquals(hoje, datas.get(0));
        assertEquals(hoje.plusDays(11), datas.get(11));
        assertEquals(hoje.plusDays(59), TrilhaCalendario.distribuir(120, hoje, prova.minusDays(7), TODOS, Set.of()).get(119));
    }

    @Test
    void planoCurtoTemRetaFinalMenor() {
        LocalDate prova = hoje.plusDays(13);
        assertEquals(prova.minusDays(3), TrilhaCalendario.retaFinal(hoje, prova));
        assertEquals(prova.minusDays(7), TrilhaCalendario.retaFinal(hoje.minusDays(20), prova));
        assertEquals(prova.minusDays(7), TrilhaCalendario.retaFinal(null, prova));
        assertEquals(hoje.plusDays(1), TrilhaCalendario.retaFinal(hoje, hoje.plusDays(1)));
        assertEquals(hoje.plusDays(1), TrilhaCalendario.retaFinal(hoje, hoje.plusDays(2)));
    }

    @Test
    void naRetaFinalOTemaVoltaMaisCedo() {
        assertTrue(TrilhaCalendario.deveReforcarNaRetaFinal(7, 10, hoje.minusDays(1), hoje));
        assertFalse(TrilhaCalendario.deveReforcarNaRetaFinal(7, 10, hoje, hoje));
        assertFalse(TrilhaCalendario.deveReforcarNaRetaFinal(8, 10, hoje.minusDays(9), hoje));
    }

    @Test
    void provaProximaJuntaTemasNoMesmoDiaSemPassarDaVespera() {
        List<LocalDate> datas = TrilhaCalendario.distribuir(12, hoje, hoje.plusDays(3), TODOS, Set.of());
        assertEquals(12, datas.size());
        assertTrue(datas.get(11).isBefore(hoje.plusDays(3)));
        assertTrue(TrilhaCalendario.distribuir(12, hoje, hoje, TODOS, Set.of()).isEmpty());
    }

    @Test
    void soEstudaNosDiasEscolhidos() {
        Map<DayOfWeek, Integer> dias = umPorDia(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY);
        List<LocalDate> datas = TrilhaCalendario.distribuir(40, hoje, hoje.plusDays(67), dias, Set.of());
        assertEquals(40, datas.size());
        assertTrue(datas.stream().allMatch(d -> dias.containsKey(d.getDayOfWeek())));
        assertEquals(hoje.plusDays(2), datas.get(0));

    }

    @Test
    void semDiaEscolhidoAntesDaProvaUsaTodos() {
        List<LocalDate> datas = TrilhaCalendario.distribuir(
                4, hoje, hoje.plusDays(2), umPorDia(DayOfWeek.FRIDAY), Set.of());
        assertEquals(List.of(hoje, hoje, hoje.plusDays(1), hoje.plusDays(1)), datas);
    }

    @Test
    void diaComMaisTempoRecebeMaisTemas() {
        assertEquals(List.of(1, 1, 2, 4), Stream.of(10, 60, 90, 180).map(TrilhaCalendario::temasNoTempo).toList());

        // Domingo com 3h e segunda com 30 min: sobra tempo, então cada dia recebe o que cabe
        Map<DayOfWeek, Integer> ritmo = Map.of(DayOfWeek.SUNDAY, 4, DayOfWeek.MONDAY, 1);
        List<LocalDate> datas = TrilhaCalendario.distribuir(7, hoje, hoje.plusDays(67), ritmo, Set.of());
        assertEquals(List.of(hoje, hoje, hoje, hoje, hoje.plusDays(1), hoje.plusDays(7), hoje.plusDays(7)), datas);

        // Sem tempo para tudo, o excesso segue a mesma proporção
        List<LocalDate> aperto = TrilhaCalendario.distribuir(20, hoje, hoje.plusDays(2), ritmo, Set.of());
        assertEquals(20, aperto.size());
        assertEquals(16, (int) aperto.stream().filter(hoje::equals).count());
    }

    @Test
    void soContaComoPerdidoODiaDeEstudo() {
        // Última resposta na quarta, hoje é domingo: passaram quinta, sexta e sábado
        LocalDate quarta = hoje.minusDays(4);
        assertEquals(3, TrilhaCalendario.diasPerdidos(quarta, hoje, TODOS, Set.of()));
        assertEquals(1, TrilhaCalendario.diasPerdidos(quarta, hoje, umPorDia(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), Set.of()));
        assertEquals(0, TrilhaCalendario.diasPerdidos(hoje.minusDays(1), hoje, TODOS, Set.of()));
        assertEquals(0, TrilhaCalendario.diasPerdidos(hoje, hoje, TODOS, Set.of()));
        assertEquals(0, TrilhaCalendario.diasPerdidos(null, hoje, TODOS, Set.of()));
    }

    @Test
    void temaComPoucosAcertosVoltaDepoisDeTresDias() {
        assertTrue(TrilhaCalendario.deveReforcar(5, 10, hoje.minusDays(3), hoje));
        assertFalse(TrilhaCalendario.deveReforcar(5, 10, hoje.minusDays(2), hoje));
        assertFalse(TrilhaCalendario.deveReforcar(6, 10, hoje.minusDays(30), hoje));
    }

    @Test
    void folgaPassaOsTemasParaOsOutrosDias() {
        Set<LocalDate> folgas = Set.of(hoje, hoje.plusDays(2));
        assertEquals(List.of(hoje.plusDays(1), hoje.plusDays(3), hoje.plusDays(4)),
                TrilhaCalendario.distribuir(3, hoje, hoje.plusDays(67), TODOS, folgas));
        assertEquals(1, TrilhaCalendario.diasPerdidos(hoje.minusDays(3), hoje, TODOS, Set.of(hoje.minusDays(1))));
    }

    @Test
    void cadaProvaTemOSeuPrazo() {
        // Dois temas para uma prova na quarta e um para outra bem depois: o prazo de perto manda no ritmo
        SortedSet<LocalDate> estudo = new TreeSet<>(hoje.datesUntil(hoje.plusDays(10)).toList());
        assertEquals(List.of(hoje, hoje, hoje.plusDays(1)),
                TrilhaCalendario.distribuirPorPrazo(List.of(hoje, hoje, hoje.plusDays(9)), estudo, TODOS));
        assertEquals(List.of(hoje, hoje.plusDays(1), hoje.plusDays(2)),
                TrilhaCalendario.distribuirPorPrazo(List.of(hoje.plusDays(4), hoje.plusDays(4), hoje.plusDays(9)), estudo, TODOS));
        assertEquals(List.of(), TrilhaCalendario.distribuirPorPrazo(List.of(), new TreeSet<>(), TODOS));
    }

    @Test
    void aVesperaDaProvaFicaLivreQuandoDa() {
        assertEquals(List.of(hoje, hoje.plusDays(1)), TrilhaCalendario.diasAntesDaProva(hoje, hoje.plusDays(3), TODOS, Set.of()));
        assertEquals(List.of(hoje), TrilhaCalendario.diasAntesDaProva(hoje, hoje.plusDays(1), TODOS, Set.of()));
        // Só estuda na sexta e a prova é na terça: usa os dias que existem
        assertEquals(List.of(hoje, hoje.plusDays(1)),
                TrilhaCalendario.diasAntesDaProva(hoje, hoje.plusDays(2), umPorDia(DayOfWeek.FRIDAY), Set.of()));
    }

    @Test
    void semDataValeOFimDoSemestre() {
        assertEquals(LocalDate.of(2027, 6, 30), TrilhaCalendario.fimDoSemestre(LocalDate.of(2027, 2, 1)));
        assertEquals(LocalDate.of(2027, 12, 15), TrilhaCalendario.fimDoSemestre(LocalDate.of(2027, 6, 10)));
        assertEquals(LocalDate.of(2027, 6, 30), TrilhaCalendario.fimDoSemestre(LocalDate.of(2026, 12, 28)));
    }
}
