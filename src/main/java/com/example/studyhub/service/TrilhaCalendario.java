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
import java.util.SortedSet;
import java.util.stream.Stream;

/** Regras de data da trilha: quando revisar um erro e quando estudar cada tema. */
public final class TrilhaCalendario {

    /** Dias finais antes da prova que ficam livres para revisão. */
    static final int DIAS_DE_REVISAO = 7;

    private static final int DIAS_DE_REVISAO_NO_PLANO_CURTO = 3;
    private static final int MINUTOS_POR_TEMA = 45;
    private static final int ACERTO_PARA_SEGUIR = 60;
    private static final int ACERTO_NA_RETA_FINAL = 80;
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
     * Primeiro dia sem tema novo, só para revisar. O plano que já começa com a prova perto tem uma reta final
     * menor, para sobrar tempo para os temas. "inicio" é null nos planos antigos.
     */
    public static LocalDate retaFinal(LocalDate inicio, LocalDate prova) {
        long total = inicio == null ? Long.MAX_VALUE : ChronoUnit.DAYS.between(inicio, prova);
        return prova.minusDays(total > DIAS_DE_REVISAO * 2 ? DIAS_DE_REVISAO
                : Math.min(DIAS_DE_REVISAO_NO_PLANO_CURTO, total / 2));
    }

    /**
     * O tema concluído com menos de 60% de acertos volta 3 dias depois. "ultima" é a resposta mais antiga do
     * tema: quem parou no meio ao refazer continua com ele no plano.
     */
    public static boolean deveReforcar(int acertos, int total, LocalDate ultima, LocalDate hoje) {
        return acertos * 100 < total * ACERTO_PARA_SEGUIR && !ultima.plusDays(DIAS_ATE_REFORCAR).isAfter(hoje);
    }

    /** Na reta final não dá para esperar: volta todo tema abaixo de 80%, já no dia seguinte. */
    public static boolean deveReforcarNaRetaFinal(int acertos, int total, LocalDate ultima, LocalDate hoje) {
        return acertos * 100 < total * ACERTO_NA_RETA_FINAL && ultima.isBefore(hoje);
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
     * as folgas ficam de fora, e "fim" é o primeiro dia sem tema novo. Se o que cabe não basta para terminar, o que falta é dividido na mesma proporção.
     */
    public static List<LocalDate> distribuir(int temasPendentes, LocalDate hoje, LocalDate fim,
                                             Map<DayOfWeek, Integer> ritmo, Set<LocalDate> folgas) {
        List<LocalDate> datas = new ArrayList<>();
        List<LocalDate> estudo = diasDeEstudo(hoje, fim, ritmo, folgas);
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

    /**
     * Dias em que dá para estudar uma matéria do semestre: até dois dias antes da prova, com a véspera livre para
     * revisar. Se a rotina do aluno não deixa nenhum, usa a véspera e, por fim, qualquer dia.
     */
    static List<LocalDate> diasAntesDaProva(LocalDate hoje, LocalDate prova, Map<DayOfWeek, Integer> ritmo,
                                            Set<LocalDate> folgas) {
        List<LocalDate> todos = hoje.datesUntil(prova).toList();
        List<LocalDate> deEstudo = todos.stream()
                .filter(d -> ritmo.containsKey(d.getDayOfWeek()) && !folgas.contains(d)).toList();
        List<LocalDate> semVespera = deEstudo.stream().filter(d -> d.isBefore(prova.minusDays(1))).toList();
        return !semVespera.isEmpty() ? semVespera : !deEstudo.isEmpty() ? deEstudo : todos;
    }

    /**
     * Dia de cada tema quando cada um tem o seu prazo. "prazos" vem em ordem e só tem dias de "estudo". Cada dia
     * recebe o que cabe ou, se for preciso mais para cumprir algum prazo, a parte dele no que falta.
     */
    static List<LocalDate> distribuirPorPrazo(List<LocalDate> prazos, SortedSet<LocalDate> estudo,
                                              Map<DayOfWeek, Integer> ritmo) {
        List<LocalDate> datas = new ArrayList<>();
        for (LocalDate dia : estudo) {
            int noDia = ritmo.getOrDefault(dia.getDayOfWeek(), 1);
            int parte = noDia;
            for (int i = datas.size(); i < prazos.size(); i++) {
                int ateOPrazo = i - datas.size() + 1;
                int cabem = quantosCabem(List.copyOf(estudo.subSet(dia, prazos.get(i).plusDays(1))), ritmo);
                parte = Math.max(parte, (ateOPrazo * noDia + cabem - 1) / cabem);
            }
            for (int i = Math.min(parte, prazos.size() - datas.size()); i > 0; i--) datas.add(dia);
        }
        return datas;
    }

    /** Fim do semestre letivo, para a matéria que ainda não tem data de prova. */
    static LocalDate fimDoSemestre(LocalDate hoje) {
        return Stream.of(LocalDate.of(hoje.getYear(), 6, 30), LocalDate.of(hoje.getYear(), 12, 15),
                LocalDate.of(hoje.getYear() + 1, 6, 30)).filter(d -> d.isAfter(hoje.plusDays(30))).findFirst().orElseThrow();
    }

    /** Quantos temas cabem nestes dias, sem apertar nenhum. */
    static int quantosCabem(List<LocalDate> estudo, Map<DayOfWeek, Integer> ritmo) {
        return estudo.stream().mapToInt(d -> ritmo.getOrDefault(d.getDayOfWeek(), 1)).sum();
    }

    /**
     * Dias em que o aluno estuda temas novos. Se nenhum dos dias escolhidos cai antes do fim, usa todos:
     * melhor um plano fora da rotina do que nenhum.
     */
    static List<LocalDate> diasDeEstudo(LocalDate hoje, LocalDate fim, Map<DayOfWeek, Integer> ritmo,
                                        Set<LocalDate> folgas) {
        if (!hoje.isBefore(fim)) return List.of();
        List<LocalDate> escolhidos = hoje.datesUntil(fim)
                .filter(d -> ritmo.containsKey(d.getDayOfWeek()) && !folgas.contains(d)).toList();
        return escolhidos.isEmpty() ? hoje.datesUntil(fim).toList() : escolhidos;
    }
}
