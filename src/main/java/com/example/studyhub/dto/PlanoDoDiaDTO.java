package com.example.studyhub.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * O que estudar hoje em uma trilha. "temas" traz os concluídos hoje e depois os que faltam para a meta;
 * a lista pode ser menor que "metaTemas" quando a prova está muito perto. "proximoDia" só vem quando hoje é
 * dia livre e ainda há tema para estudar. "faltas" conta os dias de estudo que passaram em branco desde a última
 * resposta; os temas deles já estão redivididos. "reforco" é um tema concluído com poucos acertos, para refazer.
 */
public record PlanoDoDiaDTO(String trilha, LocalDate dataProva, int diasParaProva,
                            int metaTemas, int temasFeitos, int revisoes, int cartoes, LocalDate proximoDia,
                            List<TemaDoDia> temas, int faltas, Reforco reforco) {

    public record TemaDoDia(String disciplina, String tituloDisciplina, String tema, String titulo,
                            int totalQuestoes, int respondidas, boolean feito) {}

    public record Reforco(String disciplina, String tituloDisciplina, String tema, String titulo,
                          int acertos, int totalQuestoes) {}
}
