package com.example.studyhub.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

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
     * faltassem, para a meta não mudar ao longo do dia. Em dia livre, a meta é zero.
     */
    public static int metaDoDia(int pendentes, int feitosHoje, LocalDate hoje, LocalDate prova, Set<DayOfWeek> dias) {
        int noInicioDoDia = pendentes + feitosHoje;
        if (prova != null) {
            List<LocalDate> estudo = diasDeEstudo(hoje, prova, dias);
            if (!estudo.isEmpty() && !estudo.get(0).equals(hoje)) return 0;
        }
        Integer ritmo = prova == null ? null : temasPorDia(noInicioDoDia, hoje, prova, dias);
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

    /**
     * Dia de cada tema pendente, no mesmo ritmo do plano de hoje: em cada dia de estudo, os temas que
     * faltam divididos pelos dias que faltam, arredondando para cima.
     */
    public static List<LocalDate> distribuir(int temasPendentes, LocalDate hoje, LocalDate prova, Set<DayOfWeek> dias) {
        List<LocalDate> datas = new ArrayList<>();
        List<LocalDate> estudo = diasDeEstudo(hoje, prova, dias);
        for (int i = 0; i < estudo.size(); i++) {
            int hojeEstuda = dividir(temasPendentes - datas.size(), estudo.size() - i);
            for (int j = 0; j < hojeEstuda; j++) datas.add(estudo.get(i));
        }
        return datas;
    }

    /** Quantos temas estudar por dia de estudo para terminar a tempo; null se a prova já passou. */
    public static Integer temasPorDia(int temasPendentes, LocalDate hoje, LocalDate prova, Set<DayOfWeek> dias) {
        int estudo = diasDeEstudo(hoje, prova, dias).size();
        return estudo == 0 ? null : dividir(temasPendentes, estudo);
    }

    /**
     * Dias em que o aluno estuda temas novos. Se nenhum dos dias escolhidos cai antes da prova, usa todos:
     * melhor um plano fora da rotina do que nenhum.
     */
    static List<LocalDate> diasDeEstudo(LocalDate hoje, LocalDate prova, Set<DayOfWeek> dias) {
        long ateAProva = ChronoUnit.DAYS.between(hoje, prova);
        if (ateAProva < 1) return List.of();
        // Com a prova muito perto não sobra semana de revisão: usa todos os dias até a véspera.
        LocalDate fim = ateAProva > DIAS_DE_REVISAO * 2 ? prova.minusDays(DIAS_DE_REVISAO) : prova;
        List<LocalDate> escolhidos = hoje.datesUntil(fim).filter(d -> dias.contains(d.getDayOfWeek())).toList();
        return escolhidos.isEmpty() ? hoje.datesUntil(fim).toList() : escolhidos;
    }

    private static int dividir(int temas, int dias) {
        return (temas + dias - 1) / dias;
    }
}
