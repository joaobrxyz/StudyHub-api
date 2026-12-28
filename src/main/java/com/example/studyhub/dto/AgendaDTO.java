package com.example.studyhub.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Plano dia a dia: as últimas semanas, com o que foi concluído, e depois de hoje até a véspera da prova. "provas" só
 * vem no curso superior, em que cada matéria tem a sua data; nele, "dataProva" é o fim do plano.
 */
public record AgendaDTO(LocalDate hoje, LocalDate dataProva, List<Dia> dias, List<Prova> provas) {

    public record Prova(LocalDate data, String materia) {}

    /**
     * LIVRE é um dia da semana sem estudo; FOLGA é um dia que o aluno tirou; REVISAO é um dia sem tema novo.
     * RETA_FINAL são os últimos dias, só de revisão, e VESPERA é o dia antes da prova.
     */
    public enum Tipo { ESTUDO, REVISAO, LIVRE, FOLGA, SIMULADO, RETA_FINAL, VESPERA }

    public record Dia(LocalDate data, Tipo tipo, List<Tema> temas, Simulado simulado) {}

    /**
     * "alvo" identifica o simulado para mudar o dia dele. "parte" é o 1º ou o 2º dia da prova, no ENEM, e 0 nas
     * outras. O da reta final é uma prova antiga completa.
     */
    public record Simulado(LocalDate alvo, LocalDate dia, int parte, boolean retaFinal, boolean feito, boolean movido) {}

    /** "movido" diz que o aluno escolheu o dia do tema. */
    public record Tema(String disciplina, String tituloDisciplina, String tema, String titulo,
                       int totalQuestoes, int respondidas, boolean feito, boolean movido) {}
}
