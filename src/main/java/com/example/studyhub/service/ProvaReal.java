package com.example.studyhub.service;

import com.example.studyhub.model.Questao;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Prova aplicada de verdade: as questões de um ano, na ordem de uma cor, um dia por vez. */
record ProvaReal(String instituicao, int ano, String cor, int dia, String idioma) {

    private static final int QUESTOES_POR_DIA = 90;

    ProvaReal {
        // O ENEM de 2009 não teve língua estrangeira
        if (!temRedacao(ano, dia) || ano < 2010) idioma = null;
        else if (!"espanhol".equals(idioma)) idioma = "ingles";
    }

    /** Até 2016, Linguagens e a redação eram no 2º dia. */
    private static boolean temRedacao(int ano, int dia) {
        return dia == (ano >= 2017 ? 1 : 2);
    }

    /** Nome da prova em TrilhaProva, que define o tempo. */
    String formato() {
        if (temRedacao(ano, dia)) return "espanhol".equals(idioma) ? "dia-1-espanhol" : "dia-1-ingles";
        // O dia sem redação passou de 4h30 para 5h em 2018
        return ano >= 2018 ? "dia-2" : "sem-redacao-4h30";
    }

    String nome() {
        String lingua = idioma == null ? "" : "espanhol".equals(idioma) ? " (espanhol)" : " (inglês)";
        return instituicao + " " + ano + ", prova " + cor + ", " + dia + "º dia" + lingua;
    }

    /** Ids na ordem da prova, só com a língua escolhida. Vazio se a cor não existe naquele dia. */
    List<String> questoes(List<Questao> doAno) {
        int primeira = (dia - 1) * QUESTOES_POR_DIA + 1;
        int ultima = dia * QUESTOES_POR_DIA;
        String outraLingua = "espanhol".equals(idioma) ? "-ingles-" : "-espanhol-";
        return doAno.stream()
                .filter(q -> !q.isAnulada() && q.getSlug() != null && !q.getSlug().contains(outraLingua))
                .filter(q -> numero(q) >= primeira && numero(q) <= ultima)
                .sorted(Comparator.comparingInt(this::numero))
                .map(Questao::getId)
                .toList();
    }

    private int numero(Questao questao) {
        Map<String, Integer> numeros = questao.getNumeros();
        return numeros == null ? 0 : numeros.getOrDefault(cor, 0);
    }
}
