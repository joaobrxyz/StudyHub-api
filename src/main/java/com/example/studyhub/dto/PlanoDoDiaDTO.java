package com.example.studyhub.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * O que estudar hoje em uma trilha. "temas" traz os concluídos hoje e depois os que faltam para a meta;
 * a lista pode ser menor que "metaTemas" quando a prova está muito perto. "proximoDia" só vem quando hoje é
 * dia livre e ainda há tema para estudar.
 */
public record PlanoDoDiaDTO(String trilha, LocalDate dataProva, int diasParaProva,
                            int metaTemas, int temasFeitos, int revisoes, int cartoes, LocalDate proximoDia,
                            List<TemaDoDia> temas) {

    public record TemaDoDia(String disciplina, String tituloDisciplina, String tema, String titulo,
                            int totalQuestoes, int respondidas, boolean feito) {}
}
