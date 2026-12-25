package com.example.studyhub.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** Regras de data da trilha: quando revisar um erro e quando estudar cada tema. */
public final class TrilhaCalendario {

    /** Dias finais antes da prova que ficam livres para revisão. */
    static final int DIAS_DE_REVISAO = 7;

    /** Ritmo de quem ainda não informou a data da prova. */
    static final int TEMAS_POR_DIA_PADRAO = 2;

    // O servidor roda em UTC: sem isto, o dia do aluno viraria às 21h.
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private TrilhaCalendario() {}

    public static LocalDate hoje() {
        return LocalDate.now(FUSO);
    }

    /** Dia, para o aluno, de um horário gravado no fuso do servidor. */
    public static LocalDate dia(LocalDateTime horario) {
        return horario.atZone(ZoneId.systemDefault()).withZoneSameInstant(FUSO).toLocalDate();
    }

    /**
     * Quantos temas fazem parte do plano de hoje. Conta os já concluídos hoje como se ainda
     * faltassem, para a meta não mudar ao longo do dia.
     */
    public static int metaDoDia(int pendentes, int feitosHoje, LocalDate hoje, LocalDate prova) {
        int noInicioDoDia = pendentes + feitosHoje;
        Integer ritmo = prova == null ? null : temasPorDia(noInicioDoDia, hoje, prova);
        return Math.min(noInicioDoDia, ritmo == null ? TEMAS_POR_DIA_PADRAO : ritmo);
    }

    /**
     * Revisão espaçada: o erro volta no dia seguinte; depois de acertar, a questão ainda
     * reaparece em 3 e em 7 dias. Com três acertos, sai da fila.
     */
    public static boolean deveRevisar(String status, int erros, int acertos, LocalDate ultima, LocalDate hoje) {
        if (erros == 0 || ultima == null) return false;

        int intervalo;
        if ("ERROU".equals(status)) intervalo = 1;
        else if (acertos <= 1) intervalo = 3;
        else if (acertos == 2) intervalo = 7;
        else return false;

        return !ultima.plusDays(intervalo).isAfter(hoje);
    }

    /** Distribui os temas pendentes de forma uniforme entre hoje e a semana de revisão. */
    public static List<LocalDate> distribuir(int temasPendentes, LocalDate hoje, LocalDate prova) {
        List<LocalDate> datas = new ArrayList<>();
        long dias = diasDeEstudo(hoje, prova);
        if (dias < 1) return datas;
        for (int i = 0; i < temasPendentes; i++) {
            datas.add(hoje.plusDays(i * dias / temasPendentes));
        }
        return datas;
    }

    /** Quantos temas estudar por dia para terminar a tempo; null se a prova já passou. */
    public static Integer temasPorDia(int temasPendentes, LocalDate hoje, LocalDate prova) {
        long dias = diasDeEstudo(hoje, prova);
        return dias < 1 ? null : (int) ((temasPendentes + dias - 1) / dias);
    }

    private static long diasDeEstudo(LocalDate hoje, LocalDate prova) {
        long ateAProva = ChronoUnit.DAYS.between(hoje, prova);
        // Com a prova muito perto não sobra semana de revisão: usa todos os dias até a véspera.
        return ateAProva > DIAS_DE_REVISAO * 2 ? ateAProva - DIAS_DE_REVISAO : ateAProva;
    }
}
