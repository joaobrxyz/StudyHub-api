package com.example.studyhub.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Regras de data da trilha: quando revisar um erro e quando estudar cada tema. */
public final class TrilhaCalendario {

    /** Dias finais antes da prova que ficam livres para revisão. */
    static final int DIAS_DE_REVISAO = 7;

    private static final int MINUTOS_POR_TEMA = 45;
    private static final int ACERTO_PARA_SEGUIR = 60;
    private static final int DIAS_ATE_REFORCAR = 3;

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
     * Quantos temas cabem no tempo de um dia. Um tema leva perto de 45 minutos: até 10 questões, no ritmo
     * da prova, mais a leitura das resoluções.
     */
    public static int temasNoTempo(int minutos) {
        return Math.max(1, Math.round(minutos / (float) MINUTOS_POR_TEMA));
    }

    /** Dias de estudo que passaram em branco entre a última resposta e hoje, sem contar esses dois. */
    public static int diasPerdidos(LocalDate ultima, LocalDate hoje, Map<DayOfWeek, Integer> ritmo,
                                   Set<LocalDate> folgas) {
        if (ultima == null || !ultima.isBefore(hoje)) return 0;
        return (int) ultima.plusDays(1).datesUntil(hoje)
                .filter(d -> ritmo.containsKey(d.getDayOfWeek()) && !folgas.contains(d)).count();
    }

    /**
     * O tema concluído com menos de 60% de acertos volta 3 dias depois. "ultima" é a resposta mais antiga do
     * tema: quem parou no meio ao refazer continua com ele no plano.
     */
    public static boolean deveReforcar(int acertos, int total, LocalDate ultima, LocalDate hoje) {
        return acertos * 100 < total * ACERTO_PARA_SEGUIR && !ultima.plusDays(DIAS_ATE_REFORCAR).isAfter(hoje);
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
     * Dia de cada tema pendente. "ritmo" diz quantos temas cabem em cada dia da semana; os dias livres e
     * as folgas ficam de fora. Se o que cabe não basta para terminar, o que falta é dividido na mesma proporção.
     */
    public static List<LocalDate> distribuir(int temasPendentes, LocalDate hoje, LocalDate prova,
                                             Map<DayOfWeek, Integer> ritmo, Set<LocalDate> folgas) {
        List<LocalDate> datas = new ArrayList<>();
        List<LocalDate> estudo = diasDeEstudo(hoje, prova, ritmo, folgas);
        int cabem = quantosCabem(estudo, ritmo);
        for (LocalDate dia : estudo) {
            int faltam = temasPendentes - datas.size();
            int noDia = ritmo.getOrDefault(dia.getDayOfWeek(), 1);
            int parte = Math.max(noDia, (int) (((long) faltam * noDia + cabem - 1) / cabem));
            for (int i = 0; i < Math.min(parte, faltam); i++) datas.add(dia);
            cabem -= noDia;
        }
        return datas;
    }

    /** Quantos temas cabem nestes dias, sem apertar nenhum. */
    static int quantosCabem(List<LocalDate> estudo, Map<DayOfWeek, Integer> ritmo) {
        return estudo.stream().mapToInt(d -> ritmo.getOrDefault(d.getDayOfWeek(), 1)).sum();
    }

    /**
     * Dias em que o aluno estuda temas novos. Se nenhum dos dias escolhidos cai antes da prova, usa todos:
     * melhor um plano fora da rotina do que nenhum.
     */
    static List<LocalDate> diasDeEstudo(LocalDate hoje, LocalDate prova, Map<DayOfWeek, Integer> ritmo,
                                        Set<LocalDate> folgas) {
        long ateAProva = ChronoUnit.DAYS.between(hoje, prova);
        if (ateAProva < 1) return List.of();
        // Com a prova muito perto não sobra semana de revisão: usa todos os dias até a véspera.
        LocalDate fim = ateAProva > DIAS_DE_REVISAO * 2 ? prova.minusDays(DIAS_DE_REVISAO) : prova;
        List<LocalDate> escolhidos = hoje.datesUntil(fim)
                .filter(d -> ritmo.containsKey(d.getDayOfWeek()) && !folgas.contains(d)).toList();
        return escolhidos.isEmpty() ? hoje.datesUntil(fim).toList() : escolhidos;
    }
}
