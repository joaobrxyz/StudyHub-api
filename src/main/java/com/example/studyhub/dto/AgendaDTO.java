package com.example.studyhub.dto;

import java.time.LocalDate;
import java.util.List;

/** Plano dia a dia: as últimas semanas, com o que foi concluído, e depois de hoje até a véspera da prova. */
public record AgendaDTO(LocalDate hoje, LocalDate dataProva, List<Dia> dias) {

    /** LIVRE é um dia da semana sem estudo; FOLGA é um dia que o aluno tirou; REVISAO é um dia sem tema novo. */
    public enum Tipo { ESTUDO, REVISAO, LIVRE, FOLGA }

    public record Dia(LocalDate data, Tipo tipo, List<Tema> temas) {}

    /** "movido" diz que o aluno escolheu o dia do tema. */
    public record Tema(String disciplina, String tituloDisciplina, String tema, String titulo,
                       int totalQuestoes, int respondidas, boolean feito, boolean movido) {}
}
