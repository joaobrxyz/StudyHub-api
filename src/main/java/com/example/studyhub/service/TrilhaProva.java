package com.example.studyhub.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Regras do simulado no formato da prova: 80 questões em 5 horas, com metade de acerto para passar. */
final class TrilhaProva {

    private static final int QUESTOES = 80;
    private static final int MINUTOS = 300;

    private TrilhaProva() {}

    /** Sorteia até "quantidade" ids, deixando os já respondidos para o fim da fila. */
    static List<String> sortear(List<String> ids, Collection<String> respondidas, int quantidade, Random random) {
        List<String> sorteio = new ArrayList<>(ids);
        Collections.shuffle(sorteio, random);
        sorteio.sort(Comparator.comparing(respondidas::contains));
        return sorteio.stream().limit(quantidade).toList();
    }

    // Proporcionais porque o aluno pode editar o simulado e tirar questões.
    static int duracaoMinutos(int questoes) {
        return (int) Math.ceil((double) questoes * MINUTOS / QUESTOES);
    }

    static int acertosParaPassar(int questoes) {
        return (questoes + 1) / 2;
    }
}
